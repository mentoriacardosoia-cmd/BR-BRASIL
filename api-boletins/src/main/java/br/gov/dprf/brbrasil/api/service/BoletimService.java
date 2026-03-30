package br.gov.dprf.brbrasil.api.service;

import br.gov.dprf.brbrasil.api.model.AutenticacaoResultDTO;
import br.gov.dprf.brbrasil.api.model.OcorrenciaDTO;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class BoletimService {

    private static final Logger log = LoggerFactory.getLogger(BoletimService.class);
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final JdbcTemplate jdbc;

    public BoletimService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // -------------------------------------------------------------------------
    // Consulta ocorrencias (query espelhada de OcorrenciaController.java)
    // -------------------------------------------------------------------------

    public List<OcorrenciaDTO> consultarPorCpf(int numeroComunicacao, String cpf, String uf) {
        String sql = """
                SELECT DISTINCT ocoid, ococomid, ocodataocorrencia, ocostatus
                FROM ocorrencia
                INNER JOIN ocorrenciapessoa ON ocoid  = opeocoid
                INNER JOIN pessoa           ON pesid  = opepesid
                INNER JOIN localbr          ON lbrid  = ocolocal
                WHERE (ocostatus = 'S' OR ocostatus = 'A' OR ocostatus = 'N')
                  AND ococomid = ? AND lbruf = ? AND pescpf = ?
                """;
        return jdbc.query(sql,
                (rs, i) -> new OcorrenciaDTO(
                        rs.getInt("ocoid"),
                        rs.getInt("ococomid"),
                        rs.getTimestamp("ocodataocorrencia").toLocalDateTime(),
                        rs.getString("ocostatus")),
                numeroComunicacao, uf, cpf)
                .stream()
                .filter(o -> "S".equals(o.getStatus()))
                .toList();
    }

    public List<OcorrenciaDTO> consultarPorCnpj(int numeroComunicacao, String cnpj, String uf) {
        String sql = """
                SELECT DISTINCT ocoid, ococomid, ocodataocorrencia, ocostatus
                FROM ocorrencia
                INNER JOIN ocorrenciaveiculo ON ocoid          = ocvocoid
                INNER JOIN veiculo           ON veiid          = ocvveiid
                INNER JOIN pessoajuridica    ON veiproprietario = pejid
                INNER JOIN localbr           ON lbrid           = ocolocal
                WHERE (ocostatus = 'S' OR ocostatus = 'A' OR ocostatus = 'N')
                  AND ococomid = ? AND lbruf = ? AND pejcnpj = ?
                """;
        return jdbc.query(sql,
                (rs, i) -> new OcorrenciaDTO(
                        rs.getInt("ocoid"),
                        rs.getInt("ococomid"),
                        rs.getTimestamp("ocodataocorrencia").toLocalDateTime(),
                        rs.getString("ocostatus")),
                numeroComunicacao, uf, cnpj)
                .stream()
                .filter(o -> "S".equals(o.getStatus()))
                .toList();
    }

    // -------------------------------------------------------------------------
    // Geracao do PDF + persistencia do registro de autenticidade
    // -------------------------------------------------------------------------

    public record PdfResult(byte[] bytes, String numeroControle, boolean semPersistencia) {}

    public PdfResult gerarPdf(int ocoid) {
        // Busca dados da ocorrencia
        var rows = jdbc.queryForList(
                "SELECT o.ocoid, o.ococomid, o.ocodataocorrencia, o.ocostatus, o.oconarrativa, l.lbruf " +
                "FROM ocorrencia o INNER JOIN localbr l ON l.lbrid = o.ocolocal WHERE o.ocoid = ?",
                ocoid);

        if (rows.isEmpty()) return null;
        var row = rows.get(0);

        // Busca pessoas envolvidas
        var pessoas = jdbc.queryForList(
                "SELECT DISTINCT p.pesnome, p.pescpf FROM pessoa p " +
                "INNER JOIN ocorrenciapessoa op ON op.opepesid = p.pesid " +
                "WHERE op.opeocoid = ? AND p.pescpf IS NOT NULL AND TRIM(p.pescpf) != ''",
                ocoid);

        String controle = gerarNumeroControle();
        LocalDateTime expedicao = LocalDateTime.now();
        byte[] pdfBytes = montarPdf(row, pessoas, controle, expedicao);

        // Persiste registro de autenticidade
        boolean semPersistencia = false;
        try {
            jdbc.update(
                    "INSERT INTO autenticacao (autocoid, autcontrole, autdataexpedicao) VALUES (?,?,?)",
                    ocoid, controle, Timestamp.valueOf(expedicao));
        } catch (Exception e) {
            semPersistencia = true;
            log.warn("Nao foi possivel persistir autenticacao (sem permissao de escrita?): {}", e.getMessage());
        }

        return new PdfResult(pdfBytes, controle, semPersistencia);
    }

    // -------------------------------------------------------------------------
    // Verificacao de autenticidade (logica de AutenticacaoController.java)
    // -------------------------------------------------------------------------

    public AutenticacaoResultDTO autenticar(int numeroOcorrencia, String numeroControle) {
        var rows = jdbc.queryForList(
                "SELECT autid, autocoid, autcontrole, autdataexpedicao " +
                "FROM autenticacao WHERE autocoid = ? AND autcontrole = ?",
                numeroOcorrencia, numeroControle);

        if (rows.isEmpty()) return AutenticacaoResultDTO.invalido();

        var row = rows.get(0);
        Object tsObj = row.get("autdataexpedicao");
        if (tsObj == null) tsObj = row.get("AUTDATAEXPEDICAO");
        Timestamp ts = tsObj instanceof Timestamp t ? t : null;
        return AutenticacaoResultDTO.autenticado(
                numeroOcorrencia,
                numeroControle,
                ts != null ? ts.toLocalDateTime() : null);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private String gerarNumeroControle() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }

    // Informix retorna nomes de colunas em minusculo; busca pela chave ignorando case
    private Object col(java.util.Map<String, Object> row, String name) {
        Object v = row.get(name);
        return v != null ? v : row.get(name.toLowerCase());
    }

    // Informix pode retornar campos TEXT como byte[] em vez de String
    private String colStr(java.util.Map<String, Object> row, String name) {
        Object v = col(row, name);
        if (v == null) return null;
        if (v instanceof byte[] b) return new String(b, java.nio.charset.StandardCharsets.UTF_8).trim();
        return v.toString().trim();
    }

    private byte[] montarPdf(java.util.Map<String, Object> oco, List<java.util.Map<String, Object>> pessoas,
                              String controle, LocalDateTime expedicao) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 40, 40, 60, 60);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font fontTitulo  = new Font(Font.HELVETICA, 14, Font.BOLD);
            Font fontSub     = new Font(Font.HELVETICA, 11, Font.BOLD);
            Font fontNormal  = new Font(Font.HELVETICA, 10, Font.NORMAL);
            Font fontPequena = new Font(Font.HELVETICA,  8, Font.ITALIC);

            // Cabecalho
            doc.add(new Paragraph("POLICIA RODOVIARIA FEDERAL", fontTitulo));
            doc.add(new Paragraph("BOLETIM DE ACIDENTE DE TRANSITO - BR-BRASIL", fontTitulo));
            doc.add(Chunk.NEWLINE);

            // Dados da ocorrencia
            Object dataOco = col(oco, "ocodataocorrencia");
            String dataFmt = dataOco instanceof Timestamp t
                    ? t.toLocalDateTime().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
                    : "-";

            doc.add(new Paragraph("Dados da Ocorrencia", fontSub));
            doc.add(new Paragraph("Numero da Ocorrencia : " + col(oco, "ocoid"), fontNormal));
            doc.add(new Paragraph("Numero da Comunicacao: " + col(oco, "ococomid"), fontNormal));
            doc.add(new Paragraph("Data / Hora          : " + dataFmt, fontNormal));
            doc.add(new Paragraph("UF                   : " + colStr(oco, "lbruf"), fontNormal));
            doc.add(new Paragraph("Status               : " + traduzStatus(colStr(oco, "ocostatus")), fontNormal));
            doc.add(Chunk.NEWLINE);

            // Narrativa
            String narrativa = colStr(oco, "oconarrativa");
            if (narrativa != null && !narrativa.isBlank()) {
                doc.add(new Paragraph("Narrativa", fontSub));
                doc.add(new Paragraph(narrativa, fontNormal));
                doc.add(Chunk.NEWLINE);
            }

            // Pessoas envolvidas
            if (!pessoas.isEmpty()) {
                doc.add(new Paragraph("Pessoas Envolvidas", fontSub));
                for (var p : pessoas) {
                    doc.add(new Paragraph("  - " + colStr(p, "pesnome") + "  (CPF: " + mascaraCpf(colStr(p, "pescpf")) + ")", fontNormal));
                }
                doc.add(Chunk.NEWLINE);
            }

            // Rodape de autenticidade
            doc.add(new Paragraph("_".repeat(80), fontPequena));
            doc.add(new Paragraph("Numero de Controle : " + controle, fontPequena));
            doc.add(new Paragraph("Data de Expedicao  : " + expedicao.format(FMT), fontPequena));
            doc.add(new Paragraph("Documento gerado eletronicamente pelo sistema BRBrasil - PRF.", fontPequena));

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erro ao gerar PDF: " + e.getMessage(), e);
        }
    }

    private String traduzStatus(String s) {
        return switch (s == null ? "" : s) {
            case "S" -> "Encerrada";
            case "A" -> "Em Aberto";
            case "N" -> "Nao Iniciada";
            default  -> s;
        };
    }

    private String mascaraCpf(String cpf) {
        if (cpf == null || cpf.length() < 11) return cpf;
        return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." +
               cpf.substring(6, 9) + "-" + cpf.substring(9);
    }
}
