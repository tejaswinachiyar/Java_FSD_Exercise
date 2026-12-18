package com.ridehailing.model.payment;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Customer;
import com.ridehailing.exception.InsufficientWalletBalanceException;
public final class WalletPayment extends SingleUsePayment {
    private final Customer customer;
    public WalletPayment(Customer customer){this.customer=customer;}
    @Override public PaymentStatus pay(Money amount)throws InsufficientWalletBalanceException{
        begin();
        try{customer.debitWallet(amount);return outcome(PaymentStatus.SUCCESS,"Wallet debited: "+amount);}
        catch(InsufficientWalletBalanceException e){outcome(PaymentStatus.FAILED,e.getMessage());throw e;}
    }
    @Override public PaymentMethod method(){return PaymentMethod.WALLET;}
}
