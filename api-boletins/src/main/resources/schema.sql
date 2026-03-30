-- Schema espelhando as tabelas do Informix BRBrasil (simplificado para H2)

CREATE TABLE localbr (
    lbrid  INT PRIMARY KEY AUTO_INCREMENT,
    lbruf  VARCHAR(2) NOT NULL
);

CREATE TABLE ocorrencia (
    ocoid              INT PRIMARY KEY AUTO_INCREMENT,
    ococomid           INT,
    ocodataocorrencia  TIMESTAMP,
    ocostatus          VARCHAR(1),
    ocolocal           INT,
    oconarrativa       VARCHAR(4000)
);

CREATE TABLE pessoa (
    pesid   INT PRIMARY KEY AUTO_INCREMENT,
    pesnome VARCHAR(60),
    pescpf  VARCHAR(11)
);

CREATE TABLE ocorrenciapessoa (
    opeocoid INT,
    opepesid INT
);

CREATE TABLE pessoajuridica (
    pejid         INT PRIMARY KEY AUTO_INCREMENT,
    pejrazaosocial VARCHAR(60),
    pejcnpj       VARCHAR(14)
);

CREATE TABLE veiculo (
    veiid          INT PRIMARY KEY AUTO_INCREMENT,
    veiproprietario INT
);

CREATE TABLE ocorrenciaveiculo (
    ocvocoid INT,
    ocvveiid INT
);

CREATE TABLE autenticacao (
    autid             INT PRIMARY KEY AUTO_INCREMENT,
    autocoid          INT,
    autcontrole       VARCHAR(16),
    autdataexpedicao  TIMESTAMP,
    autrelatorio      BLOB
);
