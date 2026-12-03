package blockchain.supplychain.model;

import blockchain.supplychain.util.SignatureUtil;
import java.security.PrivateKey;

public final class SupplyChainTransaction {

    private final String productId;
    private final TransactionType type;
    private final Integer fromId;
    private final String fromParty;
    private final Integer toId;
    private final String toParty;
    private final String location;
    private final String remarks;
    private final String signerPublicKey;
    private final String signature;

    public SupplyChainTransaction(String productId, TransactionType type, Integer fromId, String fromParty,
                                  Integer toId, String toParty, String location, String remarks) {
        this(productId, type, fromId, fromParty, toId, toParty, location, remarks, null, null);
    }

    public SupplyChainTransaction(String productId, TransactionType type, Integer fromId, String fromParty,
                                  Integer toId, String toParty, String location, String remarks,
                                  String signerPublicKey, String signature) {
        this.productId = productId;
        this.type = type;
        this.fromId = fromId;
        this.fromParty = fromParty;
        this.toId = toId;
        this.toParty = toParty;
        this.location = location;
        this.remarks = remarks;
        this.signerPublicKey = signerPublicKey;
        this.signature = signature;
    }

    public SupplyChainTransaction signedBy(PrivateKey privateKey, String publicKeyBase64) {
        String sig = SignatureUtil.sign(toSignableData(), privateKey);
        return new SupplyChainTransaction(productId, type, fromId, fromParty, toId, toParty,
                location, remarks, publicKeyBase64, sig);
    }

    public String getProductId()       { return productId; }
    public TransactionType getType()   { return type; }
    public Integer getFromId()         { return fromId; }
    public String getFromParty()       { return fromParty; }
    public Integer getToId()           { return toId; }
    public String getToParty()         { return toParty; }
    public String getLocation()        { return location; }
    public String getRemarks()         { return remarks; }
    public String getSignerPublicKey() { return signerPublicKey; }
    public String getSignature()       { return signature; }

    public boolean hasSignature() {
        return signature != null && !signature.isBlank()
                && signerPublicKey != null && !signerPublicKey.isBlank();
    }

    public boolean isSignatureValid() {
        return SignatureUtil.verify(toSignableData(), signature, signerPublicKey);
    }

    public String toSignableData() {
        return s(productId) + "|" + type.name() + "|" + s(fromId) + "|" + s(fromParty) + "|"
                + s(toId) + "|" + s(toParty) + "|" + s(location) + "|" + s(remarks);
    }

    public String toHashData() {
        if (!hasSignature()) {
            return toSignableData();
        }
        return toSignableData() + "|" + signerPublicKey + "|" + signature;
    }

    private static String s(Object o) {
        return o == null ? "" : o.toString();
    }
}
