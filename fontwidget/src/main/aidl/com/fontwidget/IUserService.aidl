package com.fontwidget;

interface IUserService {
    // Código de transação reservado pelo Shizuku para encerrar o serviço.
    void destroy() = 16777114;

    // Executa um comando no shell. Retorno: "<exitCode>\n<saída>".
    String exec(String command) = 1;
}
