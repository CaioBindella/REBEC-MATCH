-- A tabela mensagem pertence ao serviço de chat e não é mapeada como entidade JPA, por isso não é
-- gerada pelo Hibernate no perfil de testes. Ela é criada aqui para que a exclusão de conta, que
-- remove as mensagens do usuário, possa ser exercitada nos testes de integração.
CREATE TABLE IF NOT EXISTS mensagem (
    id INT AUTO_INCREMENT PRIMARY KEY,
    autor_id INT NOT NULL,
    leitor_id INT NOT NULL,
    estudo_id INT,
    conteudo TEXT,
    data_envio TIMESTAMP,
    data_leitura TIMESTAMP
);
