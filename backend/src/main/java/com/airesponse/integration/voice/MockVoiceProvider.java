package com.airesponse.integration.voice;

import com.airesponse.integration.ChannelDelivery;
import com.airesponse.integration.ChannelProvider;
import com.airesponse.enums.CommunicationChannel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.voice.provider", havingValue = "mock", matchIfMissing = true)
public class MockVoiceProvider implements ChannelProvider {
    public CommunicationChannel channel() { return CommunicationChannel.PHONE; }
    public ChannelDelivery send(String destination, String subject, String content) {
        return ChannelDelivery.success("call-" + UUID.randomUUID());
    }
}
