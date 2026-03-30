package br.gov.dprf.brbrasil.api.model;

import java.time.LocalDateTime;

public class AutenticacaoResultDTO {

    private boolean autenticado;
    private Integer numeroOcorrencia;
    private String numeroControle;
    private LocalDateTime dataExpedicao;
    private String mensagem;

    public static AutenticacaoResultDTO autenticado(int ocoid, String controle, LocalDateTime data) {
        AutenticacaoResultDTO r = new AutenticacaoResultDTO();
        r.autenticado = true;
        r.numeroOcorrencia = ocoid;
        r.numeroControle = controle;
        r.dataExpedicao = data;
        r.mensagem = "Documento autentico.";
        return r;
    }

    public static AutenticacaoResultDTO invalido() {
        AutenticacaoResultDTO r = new AutenticacaoResultDTO();
        r.autenticado = false;
        r.mensagem = "Documento nao encontrado ou dados inconsistentes.";
        return r;
    }

    public boolean isAutenticado() { return autenticado; }
    public Integer getNumeroOcorrencia() { return numeroOcorrencia; }
    public String getNumeroControle() { return numeroControle; }
    public LocalDateTime getDataExpedicao() { return dataExpedicao; }
    public String getMensagem() { return mensagem; }
}
