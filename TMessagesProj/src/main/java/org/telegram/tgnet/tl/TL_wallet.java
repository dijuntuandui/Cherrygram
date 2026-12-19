package org.telegram.tgnet.tl;

import org.telegram.tgnet.InputSerializedData;
import org.telegram.tgnet.OutputSerializedData;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.Vector;

import java.util.ArrayList;

/** Minimal wallet schema needed for the public profile wallet card. */
public class TL_wallet {
    public static class nftAttribute extends TLObject {
        public static final int constructor = 0x4c1ef10e;
        public String trait_type;
        public String value;

        public static nftAttribute TLdeserialize(InputSerializedData stream, int constructor, boolean exception) {
            final nftAttribute result = nftAttribute.constructor != constructor ? null : new nftAttribute();
            return TLdeserialize(nftAttribute.class, result, stream, constructor, exception);
        }

        @Override
        public void readParams(InputSerializedData stream, boolean exception) {
            trait_type = stream.readString(exception);
            value = stream.readString(exception);
        }

        @Override
        public void serializeToStream(OutputSerializedData stream) {
            stream.writeInt32(constructor);
            stream.writeString(trait_type);
            stream.writeString(value);
        }
    }

    public static class nftItem extends TLObject {
        public static final int constructor = 0x173dfaf3;
        public String collection_address;
        public String address;
        public String owner_address;
        public String index;
        public String name;
        public String description;
        public TLRPC.WebDocument image;
        public TLRPC.WebDocument image_small;
        public TLRPC.WebDocument content_url;
        public TLRPC.WebDocument lottie;
        public ArrayList<nftAttribute> attributes = new ArrayList<>();
        public TLRPC.TL_dataJSON extra;
        public TL_stars.StarGift gift;

        public static nftItem TLdeserialize(InputSerializedData stream, int constructor, boolean exception) {
            final nftItem result = nftItem.constructor != constructor ? null : new nftItem();
            return TLdeserialize(nftItem.class, result, stream, constructor, exception);
        }

        @Override
        public void readParams(InputSerializedData stream, boolean exception) {
            int flags = stream.readInt32(exception);
            if (hasFlag(flags, FLAG_0)) collection_address = stream.readString(exception);
            address = stream.readString(exception);
            owner_address = stream.readString(exception);
            index = stream.readString(exception);
            if (hasFlag(flags, FLAG_1)) name = stream.readString(exception);
            if (hasFlag(flags, FLAG_2)) description = stream.readString(exception);
            if (hasFlag(flags, FLAG_3)) image = TLRPC.WebDocument.TLdeserialize(stream, stream.readInt32(exception), exception);
            if (hasFlag(flags, FLAG_4)) image_small = TLRPC.WebDocument.TLdeserialize(stream, stream.readInt32(exception), exception);
            if (hasFlag(flags, FLAG_5)) content_url = TLRPC.WebDocument.TLdeserialize(stream, stream.readInt32(exception), exception);
            if (hasFlag(flags, FLAG_6)) lottie = TLRPC.WebDocument.TLdeserialize(stream, stream.readInt32(exception), exception);
            if (hasFlag(flags, FLAG_7)) attributes = Vector.deserialize(stream, nftAttribute::TLdeserialize, exception);
            if (hasFlag(flags, FLAG_8)) extra = TLRPC.TL_dataJSON.TLdeserialize(stream, stream.readInt32(exception), exception);
            if (hasFlag(flags, FLAG_9)) gift = TL_stars.StarGift.TLdeserialize(stream, stream.readInt32(exception), exception);
        }

        @Override
        public void serializeToStream(OutputSerializedData stream) {
            stream.writeInt32(constructor);
            int flags = 0;
            flags = setFlag(flags, FLAG_0, collection_address != null);
            flags = setFlag(flags, FLAG_1, name != null);
            flags = setFlag(flags, FLAG_2, description != null);
            flags = setFlag(flags, FLAG_3, image != null);
            flags = setFlag(flags, FLAG_4, image_small != null);
            flags = setFlag(flags, FLAG_5, content_url != null);
            flags = setFlag(flags, FLAG_6, lottie != null);
            flags = setFlag(flags, FLAG_7, attributes != null && !attributes.isEmpty());
            flags = setFlag(flags, FLAG_8, extra != null);
            flags = setFlag(flags, FLAG_9, gift != null);
            stream.writeInt32(flags);
            if (hasFlag(flags, FLAG_0)) stream.writeString(collection_address);
            stream.writeString(address);
            stream.writeString(owner_address);
            stream.writeString(index);
            if (hasFlag(flags, FLAG_1)) stream.writeString(name);
            if (hasFlag(flags, FLAG_2)) stream.writeString(description);
            if (hasFlag(flags, FLAG_3)) image.serializeToStream(stream);
            if (hasFlag(flags, FLAG_4)) image_small.serializeToStream(stream);
            if (hasFlag(flags, FLAG_5)) content_url.serializeToStream(stream);
            if (hasFlag(flags, FLAG_6)) lottie.serializeToStream(stream);
            if (hasFlag(flags, FLAG_7)) Vector.serialize(stream, attributes);
            if (hasFlag(flags, FLAG_8)) extra.serializeToStream(stream);
            if (hasFlag(flags, FLAG_9)) gift.serializeToStream(stream);
        }
    }

    public static class cardSticker extends TLObject {
        public static final int constructor = 0xf3010cba;
        public TL_stories.MediaAreaCoordinates coordinates;
        public nftItem nft;

        public static cardSticker TLdeserialize(InputSerializedData stream, int constructor, boolean exception) {
            final cardSticker result = cardSticker.constructor != constructor ? null : new cardSticker();
            return TLdeserialize(cardSticker.class, result, stream, constructor, exception);
        }

        @Override
        public void readParams(InputSerializedData stream, boolean exception) {
            coordinates = TL_stories.MediaAreaCoordinates.TLdeserialize(stream, stream.readInt32(exception), exception);
            nft = nftItem.TLdeserialize(stream, stream.readInt32(exception), exception);
        }

        @Override
        public void serializeToStream(OutputSerializedData stream) {
            stream.writeInt32(constructor);
            coordinates.serializeToStream(stream);
            nft.serializeToStream(stream);
        }
    }

    public static class card extends TLObject {
        public static final int constructor = 0x8ed043b1;
        public ArrayList<cardSticker> stickers = new ArrayList<>();
        public nftItem bg_nft_item;
        public String address;
        public long balance;

        public static card TLdeserialize(InputSerializedData stream, int constructor, boolean exception) {
            final card result = card.constructor != constructor ? null : new card();
            return TLdeserialize(card.class, result, stream, constructor, exception);
        }

        @Override
        public void readParams(InputSerializedData stream, boolean exception) {
            int flags = stream.readInt32(exception);
            if (hasFlag(flags, FLAG_0)) stickers = Vector.deserialize(stream, cardSticker::TLdeserialize, exception);
            if (hasFlag(flags, FLAG_1)) bg_nft_item = nftItem.TLdeserialize(stream, stream.readInt32(exception), exception);
            address = stream.readString(exception);
            balance = stream.readInt64(exception);
        }

        @Override
        public void serializeToStream(OutputSerializedData stream) {
            stream.writeInt32(constructor);
            int flags = 0;
            flags = setFlag(flags, FLAG_0, stickers != null && !stickers.isEmpty());
            flags = setFlag(flags, FLAG_1, bg_nft_item != null);
            stream.writeInt32(flags);
            if (hasFlag(flags, FLAG_0)) Vector.serialize(stream, stickers);
            if (hasFlag(flags, FLAG_1)) bg_nft_item.serializeToStream(stream);
            stream.writeString(address);
            stream.writeInt64(balance);
        }
    }
}
