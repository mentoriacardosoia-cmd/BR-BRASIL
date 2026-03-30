-- Dados de teste simulando registros do BR-Brasil

-- UFs
INSERT INTO localbr (lbrid, lbruf) VALUES (1, 'RJ');
INSERT INTO localbr (lbrid, lbruf) VALUES (2, 'SP');
INSERT INTO localbr (lbrid, lbruf) VALUES (3, 'MG');

-- Ocorrências
INSERT INTO ocorrencia (ocoid, ococomid, ocodataocorrencia, ocostatus, ocolocal, oconarrativa)
VALUES (1001, 5001, '2007-05-20 14:30:00', 'S', 1,
    'Colisao traseira na BR-116 KM 320, sentido sul. Dois veiculos envolvidos. Nao houve vitimas fatais.');

INSERT INTO ocorrencia (ocoid, ococomid, ocodataocorrencia, ocostatus, ocolocal, oconarrativa)
VALUES (1002, 5002, '2009-11-03 08:15:00', 'S', 2,
    'Saida de pista na Via Dutra KM 150. Um veiculo envolvido. Uma vitima com ferimentos leves.');

INSERT INTO ocorrencia (ocoid, ococomid, ocodataocorrencia, ocostatus, ocolocal, oconarrativa)
VALUES (1003, 5003, '2010-03-15 22:45:00', 'A', 3,
    'Ocorrencia ainda em aberto - nao deve ser exibida ao cidadao.');

-- Pessoas (Pessoa Fisica)
INSERT INTO pessoa (pesid, pesnome, pescpf) VALUES (1, 'JOAO DA SILVA PEREIRA',  '12345678901');
INSERT INTO pessoa (pesid, pesnome, pescpf) VALUES (2, 'MARIA SOUZA SANTOS',     '98765432100');

-- Vinculo pessoa <-> ocorrencia
INSERT INTO ocorrenciapessoa (opeocoid, opepesid) VALUES (1001, 1);
INSERT INTO ocorrenciapessoa (opeocoid, opepesid) VALUES (1001, 2);
INSERT INTO ocorrenciapessoa (opeocoid, opepesid) VALUES (1002, 2);

-- Pessoa Juridica
INSERT INTO pessoajuridica (pejid, pejrazaosocial, pejcnpj)
VALUES (1, 'TRANSPORTADORA ROTA SUL LTDA', '12345678000195');

-- Veiculo de PJ
INSERT INTO veiculo (veiid, veiproprietario) VALUES (10, 1);

-- Vinculo veiculo <-> ocorrencia
INSERT INTO ocorrenciaveiculo (ocvocoid, ocvveiid) VALUES (1001, 10);

-- Registro de autenticidade de um PDF ja gerado anteriormente
INSERT INTO autenticacao (autocoid, autcontrole, autdataexpedicao)
VALUES (1001, 'CTRL1234567890AB', '2026-03-20 10:30:00');
