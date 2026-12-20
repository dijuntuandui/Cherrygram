package org.telegram.tgnet.tl;

import org.telegram.tgnet.InputSerializedData;
import org.telegram.tgnet.OutputSerializedData;
import org.telegram.tgnet.TLMethod;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.Vector;

/** Isolated per-request layer wrapper, used only for public wallet-card lookup. */
public class TL_invokeWithLayer extends TLMethod<TLObject> {
    public static final int constructor = 0xda9b0d0d;
    public static final int RESP_FULL = 1;
    public static final int RESP_ADDRESSES = 2;

    public static volatile String lastError;

    public int layer;
    public TLObject query;
    public int responseKind;

    public TL_invokeWithLayer(int layer, TLObject query, int responseKind) {
        this.layer = layer;
        this.query = query;
        this.responseKind = responseKind;
    }

    @Override
    public TLObject deserializeResponseT(InputSerializedData stream, int constructor, boolean exception) {
        lastError = null;
        try {
            if (responseKind == RESP_ADDRESSES && constructor == TL_wallet.userAddresses.constructor) {
                TL_wallet.userAddresses res = new TL_wallet.userAddresses();
                // Only addresses are needed; stop before the users vector to avoid
                // depending on newer User schema fields in the isolated layer response.
                res.addresses = Vector.deserialize(stream, TL_wallet.walletUserAddress::TLdeserialize, exception);
                return res;
            }
            if (responseKind == RESP_FULL && constructor == TLRPC.TL_users_userFull.constructor) {
                return TLRPC.TL_users_userFull.TLdeserialize(stream, constructor, exception);
            }
            lastError = "unexpected constructor 0x" + Integer.toHexString(constructor);
        } catch (Throwable t) {
            lastError = t.getClass().getSimpleName() + ": " + t.getMessage();
        }
        return null;
    }

    @Override
    public void serializeToStream(OutputSerializedData stream) {
        stream.writeInt32(constructor);
        stream.writeInt32(layer);
        query.serializeToStream(stream);
    }
}
