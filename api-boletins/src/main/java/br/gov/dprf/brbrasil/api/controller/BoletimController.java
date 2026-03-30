package br.gov.dprf.brbrasil.api.controller;

import br.gov.dprf.brbrasil.api.model.AutenticacaoResultDTO;
import br.gov.dprf.brbrasil.api.model.OcorrenciaDTO;
import br.gov.dprf.brbrasil.api.service.BoletimService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/boletins")
public class BoletimController {

    private final BoletimService service;

    public BoletimController(BoletimService service) {
        this.service = service;
    }

    /**
     * Endpoint 1 — Consulta ocorrencias pelo numero de comunicacao + CPF/CNPJ + UF.
     * Retorna a lista de ocorrencias encerradas encontradas (status 'S').
     *
     * Exemplos:
     *   GET /api/boletins/consultar?numeroComunicacao=1807367&tipoPessoa=F&documento=04789913988&uf=PR
     *   GET /api/boletins/consultar?numeroComunicacao=1807367&tipoPessoa=J&documento=&uf=PR
     */
    @GetMapping("/consultar")
    public ResponseEntity<?> consultar(
            @RequestParam int numeroComunicacao,
            @RequestParam String tipoPessoa,
            @RequestParam String documento,
            @RequestParam String uf) {

        if (!tipoPessoa.equalsIgnoreCase("F") && !tipoPessoa.equalsIgnoreCase("J")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erro", "tipoPessoa deve ser 'F' (Fisica) ou 'J' (Juridica)"));
        }

        List<OcorrenciaDTO> ocorrencias = tipoPessoa.equalsIgnoreCase("F")
                ? service.consultarPorCpf(numeroComunicacao, documento, uf)
                : service.consultarPorCnpj(numeroComunicacao, documento, uf);

        if (ocorrencias.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("erro", "Nenhuma ocorrencia encerrada encontrada para os dados informados."));
        }

        return ResponseEntity.ok(ocorrencias);
    }

    /**
     * Gera o PDF de uma ocorrencia especifica pelo ocoid.
     * Persiste o registro de autenticidade e retorna o PDF com o numero de controle no cabecalho.
     *
     * Exemplo:
     *   GET /api/boletins/consultar/1/pdf
     */
    @GetMapping("/consultar/{ocoid}/pdf")
    public ResponseEntity<byte[]> gerarPdf(@PathVariable int ocoid) {
        BoletimService.PdfResult resultado = service.gerarPdf(ocoid);

        if (resultado == null) {
            return ResponseEntity.notFound().build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "boletim-" + ocoid + ".pdf");
        headers.set("X-Numero-Controle", resultado.numeroControle());
        if (resultado.semPersistencia()) {
            headers.set("X-Aviso", "Registro de autenticidade nao persistido - permissao de escrita necessaria");
        }

        return ResponseEntity.ok().headers(headers).body(resultado.bytes());
    }

    /**
     * Endpoint 2 — Verifica autenticidade de um documento ja emitido.
     *
     * Exemplo:
     *   GET /api/boletins/autenticar?numeroOcorrencia=1&numeroControle=1284bbb46e37ecbc
     */
    @GetMapping("/autenticar")
    public ResponseEntity<AutenticacaoResultDTO> autenticar(
            @RequestParam int numeroOcorrencia,
            @RequestParam String numeroControle) {

        AutenticacaoResultDTO resultado = service.autenticar(numeroOcorrencia, numeroControle);
        HttpStatus status = resultado.isAutenticado() ? HttpStatus.OK : HttpStatus.NOT_FOUND;
        return ResponseEntity.status(status).body(resultado);
    }
}
