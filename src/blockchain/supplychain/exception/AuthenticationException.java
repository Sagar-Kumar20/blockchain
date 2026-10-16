package blockchain.supplychain.exception;

/** Wrong username, password or role - or the account is not approved. */
public class AuthenticationException extends SupplyChainException {

    public AuthenticationException(String message) {
        super(message);
    }
}
