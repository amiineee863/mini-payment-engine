package com.minipay.adapter.bank.beta;

import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Second fake bank, nothing like the first one: amounts are text with a comma, errors are exceptions.
 * Same magic amounts: x,51 = no money, x,91 = bank down.
 */
@Component
public class BetaBankClient {

    public enum Problem { NOT_ENOUGH_MONEY, MAINTENANCE }

    public static class BetaBankException extends Exception {
        private final Problem problem;

        BetaBankException(Problem problem) {
            super(problem.name());
            this.problem = problem;
        }

        public Problem problem() {
            return problem;
        }
    }

    public record Order(String label, String amount, String currency) {}

    public String open(Order order) throws BetaBankException {
        if (order.amount().endsWith(",51")) {
            throw new BetaBankException(Problem.NOT_ENOUGH_MONEY);
        }
        if (order.amount().endsWith(",91")) {
            throw new BetaBankException(Problem.MAINTENANCE);
        }
        return "beta/" + UUID.randomUUID();
    }

    public void confirm(String ticket) throws BetaBankException {
    }

    public void drop(String ticket) throws BetaBankException {
    }

    public void giveBack(String ticket, String amount) throws BetaBankException {
    }
}
