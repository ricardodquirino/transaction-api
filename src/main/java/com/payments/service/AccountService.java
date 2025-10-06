package com.payments.service;


import com.payments.domain.Account;


public interface AccountService {
    Account create(String documentNumber) ;
    Account findByDocumentNumber(String documentNumber) ;
}
