package br.gov.dprf.brbrasil.api.model;

import java.time.LocalDateTime;

public class OcorrenciaDTO {

    private int ocoid;
    private int ococomid;
    private LocalDateTime dataOcorrencia;
    private String status;

    public OcorrenciaDTO(int ocoid, int ococomid, LocalDateTime dataOcorrencia, String status) {
        this.ocoid = ocoid;
        this.ococomid = ococomid;
        this.dataOcorrencia = dataOcorrencia;
        this.status = status;
    }

    public int getOcoid() { return ocoid; }
    public int getOcocomid() { return ococomid; }
    public LocalDateTime getDataOcorrencia() { return dataOcorrencia; }
    public String getStatus() { return status; }
}
