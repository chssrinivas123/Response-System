package com.airesponse.integration.sms;

import com.airesponse.integration.ChannelDelivery;
import com.airesponse.integration.ChannelProvider;
import com.airesponse.enums.CommunicationChannel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.sms.provider", havingValue = "mock", matchIfMissing = true)
public class MockSmsProvider implements ChannelProvider {
    public CommunicationChannel channel() { return CommunicationChannel.SMS; }
    public ChannelDelivery send(String destination, String subject, String content) {
        return ChannelDelivery.success("sms-" + UUID.randomUUID());
    }
}
