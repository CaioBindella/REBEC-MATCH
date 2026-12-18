-- Exclusao logica de contas (soft delete com anonimizacao).
-- A exclusao de uma conta deixa de remover a linha de usuario: a API registra a data em excluido_em,
-- anonimiza os dados pessoais (nome, e-mail, documento, telefone, endereco, CEP, data de nascimento
-- e sexo) e remove as respostas do formulario de perfil, as notificacoes e as mensagens do usuario.
-- Candidaturas, matches e estudos permanecem, ligados apenas ao nome ficticio do perfil.
ALTER TABLE usuario ADD COLUMN excluido_em DATETIME NULL;
