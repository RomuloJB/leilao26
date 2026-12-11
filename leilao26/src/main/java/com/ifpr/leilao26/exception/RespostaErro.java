package com.ifpr.leilao26.exception;

public final class RespostaErro {

    private RespostaErro() {}

    public static String codigoPara(int status) {
        return switch (status) {
            case 400 -> "REQUISICAO_INVALIDA";
            case 401 -> "NAO_AUTENTICADO";
            case 403 -> "ACESSO_NEGADO";
            case 404 -> "NAO_ENCONTRADO";
            case 405 -> "METODO_NAO_PERMITIDO";
            case 409 -> "CONFLITO";
            case 413 -> "ARQUIVO_MUITO_GRANDE";
            case 415 -> "TIPO_NAO_SUPORTADO";
            case 503 -> "SERVICO_INDISPONIVEL";
            default -> status >= 500 ? "ERRO_INTERNO" : "ERRO";
        };
    }

    public static String mensagemPara(int status) {
        return switch (status) {
            case 400 -> "Requisição inválida.";
            case 401 -> "Faça login para acessar este recurso.";
            case 403 -> "Você não tem permissão para realizar esta operação.";
            case 404 -> "Recurso não encontrado.";
            case 405 -> "Método HTTP não permitido para este endereço.";
            case 409 -> "A operação conflita com o estado atual do recurso.";
            case 413 -> "O arquivo excede o tamanho máximo permitido.";
            case 415 -> "Tipo de conteúdo não suportado.";
            case 503 -> "Serviço temporariamente indisponível. Tente novamente mais tarde.";
            default -> status >= 500
                ? "Ocorreu um erro inesperado. Tente novamente mais tarde."
                : "Não foi possível processar a requisição.";
        };
    }
}
