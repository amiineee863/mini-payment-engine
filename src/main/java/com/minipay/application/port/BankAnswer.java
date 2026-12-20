package com.minipay.application.port;

public sealed interface BankAnswer {

    record Approved(String reference) implements BankAnswer {}

    record Refused(String reason) implements BankAnswer {}
}
