package dev.vitinh0z.backend.shared;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

// Roda a ação só se a transação atual for confirmada. Serve para e-mail:
// se o commit falhar, ninguém recebe aviso de algo que não aconteceu.
public final class DepoisDoCommit {

    private DepoisDoCommit() {
    }

    public static void executar(Runnable acao) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            acao.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                acao.run();
            }
        });
    }
}
