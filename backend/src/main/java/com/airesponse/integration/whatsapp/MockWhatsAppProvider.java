package com.airesponse.integration.whatsapp;

import com.airesponse.integration.ChannelDelivery;
import com.airesponse.integration.ChannelProvider;
import com.airesponse.enums.CommunicationChannel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.whatsapp.provider", havingValue = "mock", matchIfMissing = true)
public class MockWhatsAppProvider implements ChannelProvider {
    public CommunicationChannel channel() { return CommunicationChannel.WHATSAPP; }
    public ChannelDelivery send(String destination, String subject, String content) {
        return ChannelDelivery.success("wa-" + UUID.randomUUID());
    }
}
