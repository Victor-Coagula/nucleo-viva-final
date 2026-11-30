package br.com.nviva.seguranca;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import br.com.nviva.util.ApiException;

/** Bloqueia quem tenta entrar muitas vezes seguidas: no máximo 10 tentativas a cada 15 minutos. */
@Component
public class LimiteDeLogin {

    private static final int MAXIMO_TENTATIVAS = 10;
    private static final long JANELA_MS = 15L * 60 * 1000;

    private final Map<String, Deque<Long>> tentativas = new HashMap<>();

    public synchronized void registrarTentativa(String ip) {
        long agora = System.currentTimeMillis();
        Deque<Long> lista = tentativas.computeIfAbsent(ip, k -> new ArrayDeque<>());
        while (!lista.isEmpty() && agora - lista.peekFirst() > JANELA_MS) {
            lista.pollFirst();
        }
        if (lista.size() >= MAXIMO_TENTATIVAS) {
            throw new ApiException(429, "Muitas tentativas de login. Aguarde 15 minutos e tente novamente.");
        }
        lista.addLast(agora);
    }
}
