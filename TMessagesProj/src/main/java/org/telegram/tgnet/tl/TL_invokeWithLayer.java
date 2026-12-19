package org.telegram.tgnet.tl;

import org.telegram.tgnet.InputSerializedData;
import org.telegram.tgnet.OutputSerializedData;
import org.telegram.tgnet.TLMethod;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

/** Isolated per-request layer wrapper, used only for public wallet-card lookup. */
public class TL_invokeWithLayer extends TLMethod<TLRPC.TL_users_userFull> {
    public static final int constructor = 0xda9b0d0d;
    public int layer;
    public TLObject query;
    public TL_invokeWithLayer(int layer, TLObject query) { this.layer = layer; this.query = query; }
    @Override public TLRPC.TL_users_userFull deserializeResponseT(InputSerializedData stream, int constructor, boolean exception) {
        return TLRPC.TL_users_userFull.TLdeserialize(stream, constructor, exception);
    }
    @Override public void serializeToStream(OutputSerializedData stream) {
        stream.writeInt32(constructor);
        stream.writeInt32(layer);
        query.serializeToStream(stream);
    }
}
