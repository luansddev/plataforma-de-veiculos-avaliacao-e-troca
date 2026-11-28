-- =============================================================================
-- Plataforma de Veículos com Avaliação e Troca — DDL PostgreSQL (Seção 7)
-- 14 Tabelas relacionais com UNIQUE, CHECK, FOREIGN KEY (ON DELETE RESTRICT)
-- e índice composto em veiculos_catalogo(status, modelo_id, preco).
-- =============================================================================

-- 1. USUÁRIOS (RF01, RF02, RF03, RF12, RN01, RN02, RN04)
CREATE TABLE IF NOT EXISTS usuarios (
    id              BIGSERIAL PRIMARY KEY,
    nome            VARCHAR(150) NOT NULL,
    email           VARCHAR(255) NOT NULL,
    senha_hash      VARCHAR(255) NOT NULL,
    telefone        VARCHAR(40),
    perfil          VARCHAR(20)  NOT NULL DEFAULT 'USUARIO',
    ativo           BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT ck_usuarios_perfil CHECK (perfil IN ('USUARIO', 'GESTOR'))
);

-- 2. MARCAS (RF10, RN07)
CREATE TABLE IF NOT EXISTS marcas (
    id              BIGSERIAL PRIMARY KEY,
    nome            VARCHAR(120) NOT NULL,
    ativa           BOOLEAN      NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_marcas_nome UNIQUE (nome)
);

-- 3. MODELOS (RF10, RN07, RN17)
CREATE TABLE IF NOT EXISTS modelos (
    id                      BIGSERIAL PRIMARY KEY,
    marca_id                BIGINT           NOT NULL,
    nome                    VARCHAR(120)     NOT NULL,
    categoria               VARCHAR(60)      NOT NULL,
    pressao_dianteira_psi   DOUBLE PRECISION NOT NULL,
    pressao_traseira_psi    DOUBLE PRECISION NOT NULL,
    codigo_fipe_marca       VARCHAR(40)      NOT NULL,
    codigo_fipe_modelo      VARCHAR(40)      NOT NULL,
    ativo                   BOOLEAN          NOT NULL DEFAULT TRUE,
    criado_em               TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em           TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_modelos_marca FOREIGN KEY (marca_id) REFERENCES marcas (id) ON DELETE RESTRICT,
    CONSTRAINT uk_modelos_marca_nome UNIQUE (marca_id, nome),
    CONSTRAINT ck_modelos_pressao_psi CHECK (pressao_dianteira_psi > 0 AND pressao_traseira_psi > 0)
);

-- 4. VEÍCULOS DO CATÁLOGO (RF05 a RF08, RF11, RN05, RN06, RN08, RN29, RN30)
CREATE TABLE IF NOT EXISTS veiculos_catalogo (
    id              BIGSERIAL PRIMARY KEY,
    modelo_id       BIGINT         NOT NULL,
    ano_fabricacao  INTEGER        NOT NULL,
    ano_modelo      INTEGER        NOT NULL,
    cor             VARCHAR(60)    NOT NULL,
    km              INTEGER        NOT NULL,
    combustivel     VARCHAR(40)    NOT NULL,
    cambio          VARCHAR(40)    NOT NULL,
    preco           NUMERIC(12, 2) NOT NULL,
    descricao       TEXT,
    foto_url        VARCHAR(500),
    placa           VARCHAR(10)    NOT NULL,
    status          VARCHAR(20)    NOT NULL DEFAULT 'DISPONIVEL',
    reservado_ate   TIMESTAMP,
    criado_em       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em   TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_veiculos_catalogo_modelo FOREIGN KEY (modelo_id) REFERENCES modelos (id) ON DELETE RESTRICT,
    CONSTRAINT uk_veiculos_catalogo_placa UNIQUE (placa),
    CONSTRAINT ck_veiculos_catalogo_preco CHECK (preco > 0),
    CONSTRAINT ck_veiculos_catalogo_km CHECK (km >= 0),
    CONSTRAINT ck_veiculos_catalogo_anos CHECK (ano_modelo >= ano_fabricacao),
    CONSTRAINT ck_veiculos_catalogo_status CHECK (status IN ('DISPONIVEL', 'RESERVADO', 'VENDIDO'))
);

-- Índice composto para acelerar filtros públicos do catálogo e motor de sugestões (RN05, RN25)
CREATE INDEX IF NOT EXISTS idx_veiculos_catalogo_status_modelo_preco
    ON veiculos_catalogo (status, modelo_id, preco);

-- 5. VEÍCULOS DO USUÁRIO / GARAGEM (RF18, RF22, RN03, RN09, RN14, RN17)
CREATE TABLE IF NOT EXISTS veiculos_usuario (
    id                      BIGSERIAL PRIMARY KEY,
    usuario_id              BIGINT      NOT NULL,
    modelo_id               BIGINT      NOT NULL,
    ano_modelo              INTEGER     NOT NULL,
    cor                     VARCHAR(60) NOT NULL,
    km                      INTEGER     NOT NULL,
    combustivel             VARCHAR(40) NOT NULL,
    cambio                  VARCHAR(40) NOT NULL,
    placa                   VARCHAR(10) NOT NULL,
    data_ultima_calibragem  DATE,
    status                  VARCHAR(20) NOT NULL DEFAULT 'ATIVO',
    criado_em               TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em           TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_veiculos_usuario_proprietario FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE RESTRICT,
    CONSTRAINT fk_veiculos_usuario_modelo FOREIGN KEY (modelo_id) REFERENCES modelos (id) ON DELETE RESTRICT,
    CONSTRAINT uk_veiculo_usuario_placa UNIQUE (usuario_id, placa),
    CONSTRAINT ck_veiculos_usuario_km CHECK (km >= 0),
    CONSTRAINT ck_veiculos_usuario_status CHECK (status IN ('ATIVO', 'TROCADO', 'REMOVIDO'))
);

-- 6. TIPOS DE PROBLEMA (RF13, RN10, RN13)
CREATE TABLE IF NOT EXISTS tipos_problema (
    id                      BIGSERIAL PRIMARY KEY,
    nome                    VARCHAR(150)   NOT NULL,
    descricao               TEXT,
    mao_de_obra_estimada    NUMERIC(12, 2) NOT NULL,
    ativo                   BOOLEAN        NOT NULL DEFAULT TRUE,
    criado_em               TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em           TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_tipos_problema_nome UNIQUE (nome),
    CONSTRAINT ck_tipos_problema_mao_de_obra CHECK (mao_de_obra_estimada >= 0)
);

-- 7. PEÇAS DE REPOSIÇÃO (RF13, RF20, RN11, RN12)
CREATE TABLE IF NOT EXISTS pecas (
    id                  BIGSERIAL PRIMARY KEY,
    tipo_problema_id    BIGINT         NOT NULL,
    modelo_id           BIGINT,
    nome                VARCHAR(150)   NOT NULL,
    marca_peca          VARCHAR(100)   NOT NULL,
    preco               NUMERIC(12, 2) NOT NULL,
    vida_util_km        INTEGER        NOT NULL,
    nota_qualidade      INTEGER        NOT NULL,
    ativa               BOOLEAN        NOT NULL DEFAULT TRUE,
    criado_em           TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pecas_tipo_problema FOREIGN KEY (tipo_problema_id) REFERENCES tipos_problema (id) ON DELETE RESTRICT,
    CONSTRAINT fk_pecas_modelo FOREIGN KEY (modelo_id) REFERENCES modelos (id) ON DELETE RESTRICT,
    CONSTRAINT ck_pecas_preco CHECK (preco > 0),
    CONSTRAINT ck_pecas_vida_util CHECK (vida_util_km > 0),
    CONSTRAINT ck_pecas_nota_qualidade CHECK (nota_qualidade BETWEEN 1 AND 5)
);

-- 8. PROBLEMAS DO VEÍCULO (RF19, RN10, RN13)
CREATE TABLE IF NOT EXISTS problemas_veiculo (
    id                  BIGSERIAL PRIMARY KEY,
    veiculo_usuario_id  BIGINT      NOT NULL,
    tipo_problema_id    BIGINT      NOT NULL,
    gravidade           VARCHAR(20) NOT NULL,
    descricao           TEXT,
    status              VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',
    resolvido_em        TIMESTAMP,
    criado_em           TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em       TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_problemas_veiculo_usuario FOREIGN KEY (veiculo_usuario_id) REFERENCES veiculos_usuario (id) ON DELETE RESTRICT,
    CONSTRAINT fk_problemas_tipo_problema FOREIGN KEY (tipo_problema_id) REFERENCES tipos_problema (id) ON DELETE RESTRICT,
    CONSTRAINT ck_problemas_gravidade CHECK (gravidade IN ('BAIXA', 'MEDIA', 'ALTA')),
    CONSTRAINT ck_problemas_status CHECK (status IN ('PENDENTE', 'RESOLVIDO'))
);

-- 9. PLANOS DE MANUTENÇÃO PREVENTIVA POR MODELO (RF14, RN15)
CREATE TABLE IF NOT EXISTS planos_manutencao (
    id              BIGSERIAL PRIMARY KEY,
    modelo_id       BIGINT       NOT NULL,
    item            VARCHAR(180) NOT NULL,
    intervalo_km    INTEGER,
    intervalo_meses INTEGER,
    observacao      TEXT,
    criado_em       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_planos_manutencao_modelo FOREIGN KEY (modelo_id) REFERENCES modelos (id) ON DELETE RESTRICT,
    CONSTRAINT ck_planos_manutencao_intervalos CHECK (
        (intervalo_km IS NOT NULL AND intervalo_km > 0)
        OR (intervalo_meses IS NOT NULL AND intervalo_meses > 0)
    )
);

-- 10. MANUTENÇÕES / REVISÕES REALIZADAS (RF21, RN15, RN16)
CREATE TABLE IF NOT EXISTS manutencoes_realizadas (
    id                  BIGSERIAL PRIMARY KEY,
    veiculo_usuario_id  BIGINT    NOT NULL,
    plano_manutencao_id BIGINT    NOT NULL,
    data                DATE      NOT NULL,
    km                  INTEGER   NOT NULL,
    observacao          TEXT,
    criado_em           TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_manutencoes_veiculo_usuario FOREIGN KEY (veiculo_usuario_id) REFERENCES veiculos_usuario (id) ON DELETE RESTRICT,
    CONSTRAINT fk_manutencoes_plano FOREIGN KEY (plano_manutencao_id) REFERENCES planos_manutencao (id) ON DELETE RESTRICT,
    CONSTRAINT ck_manutencoes_km CHECK (km >= 0)
);

-- 11. PARÂMETROS GLOBAIS DO MOTOR DE AVALIAÇÃO E TROCA (RF15, RN20, RN24)
CREATE TABLE IF NOT EXISTS parametros (
    id              BIGSERIAL PRIMARY KEY,
    chave           VARCHAR(100) NOT NULL,
    valor           VARCHAR(100) NOT NULL,
    descricao       TEXT,
    criado_em       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_parametros_chave UNIQUE (chave)
);

-- 12. CACHE DE VALORES DA TABELA FIPE (RF23, RN19, RNF14)
CREATE TABLE IF NOT EXISTS cache_fipe (
    id              BIGSERIAL PRIMARY KEY,
    chave           VARCHAR(200)   NOT NULL,
    valor_fipe      NUMERIC(12, 2) NOT NULL,
    mes_referencia  VARCHAR(60)    NOT NULL,
    consultado_em   TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    criado_em       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em   TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_cache_fipe_chave UNIQUE (chave),
    CONSTRAINT ck_cache_fipe_valor CHECK (valor_fipe > 0)
);

-- 13. AVALIAÇÕES DE VEÍCULOS DO USUÁRIO (RF24, RF25, RN18 a RN24)
CREATE TABLE IF NOT EXISTS avaliacoes (
    id                      BIGSERIAL PRIMARY KEY,
    veiculo_usuario_id      BIGINT         NOT NULL,
    valor_fipe              NUMERIC(12, 2) NOT NULL,
    mes_referencia_fipe     VARCHAR(60)    NOT NULL,
    nota_lataria_pintura    INTEGER        NOT NULL,
    nota_pneus_rodas        INTEGER        NOT NULL,
    nota_motor_cambio       INTEGER        NOT NULL,
    nota_interior           INTEGER        NOT NULL,
    nota_documentacao       INTEGER        NOT NULL,
    checklist               TEXT           NOT NULL,
    pontuacao_estado        INTEGER        NOT NULL,
    classe_estado           VARCHAR(20)    NOT NULL,
    km_avaliado             INTEGER        NOT NULL,
    fator_estado            NUMERIC(6, 4)  NOT NULL,
    fator_km                NUMERIC(6, 4)  NOT NULL,
    custo_reparos           NUMERIC(12, 2) NOT NULL,
    valor_calculado         NUMERIC(12, 2) NOT NULL,
    valor_final             NUMERIC(12, 2) NOT NULL,
    ajuste_justificativa    TEXT,
    ajustado_por            VARCHAR(150),
    ajustado_em             TIMESTAMP,
    status                  VARCHAR(20)    NOT NULL DEFAULT 'VALIDA',
    valida_ate              TIMESTAMP      NOT NULL,
    criado_em               TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em           TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_avaliacoes_veiculo_usuario FOREIGN KEY (veiculo_usuario_id) REFERENCES veiculos_usuario (id) ON DELETE RESTRICT,
    CONSTRAINT ck_avaliacoes_notas_checklist CHECK (
        nota_lataria_pintura BETWEEN 0 AND 3
        AND nota_pneus_rodas BETWEEN 0 AND 3
        AND nota_motor_cambio BETWEEN 0 AND 3
        AND nota_interior BETWEEN 0 AND 3
        AND nota_documentacao BETWEEN 0 AND 3
        AND pontuacao_estado BETWEEN 0 AND 15
    ),
    CONSTRAINT ck_avaliacoes_classe_estado CHECK (classe_estado IN ('RUIM', 'REGULAR', 'BOM', 'EXCELENTE')),
    CONSTRAINT ck_avaliacoes_status CHECK (status IN ('VALIDA', 'EXPIRADA')),
    CONSTRAINT ck_avaliacoes_valores CHECK (valor_fipe > 0 AND custo_reparos >= 0 AND valor_calculado >= 0 AND valor_final >= 0)
);

-- 14. PROPOSTAS DE TROCA (RF27 a RF30, RN26 a RN31)
CREATE TABLE IF NOT EXISTS propostas_troca (
    id                  BIGSERIAL PRIMARY KEY,
    avaliacao_id        BIGINT         NOT NULL,
    veiculo_catalogo_id BIGINT         NOT NULL,
    preco_catalogo      NUMERIC(12, 2) NOT NULL,
    valor_avaliado      NUMERIC(12, 2) NOT NULL,
    diferenca           NUMERIC(12, 2) NOT NULL,
    status              VARCHAR(20)    NOT NULL DEFAULT 'PENDENTE',
    decidido_por        VARCHAR(150),
    decidido_em         TIMESTAMP,
    criado_em           TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em       TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_propostas_avaliacao FOREIGN KEY (avaliacao_id) REFERENCES avaliacoes (id) ON DELETE RESTRICT,
    CONSTRAINT fk_propostas_veiculo_catalogo FOREIGN KEY (veiculo_catalogo_id) REFERENCES veiculos_catalogo (id) ON DELETE RESTRICT,
    CONSTRAINT ck_propostas_status CHECK (status IN ('PENDENTE', 'ACEITA', 'RECUSADA', 'CANCELADA', 'CONCLUIDA', 'EXPIRADA'))
);
