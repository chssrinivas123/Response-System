package com.airesponse.integration;

import com.airesponse.enums.CommunicationChannel;

public record ChannelDelivery(boolean success, String providerMessageId, String errorMessage) {
    public static ChannelDelivery success(String providerMessageId) {
        return new ChannelDelivery(true, providerMessageId, null);
    }
    public static ChannelDelivery failure(String errorMessage) {
        return new ChannelDelivery(false, null, errorMessage);
    }
}
