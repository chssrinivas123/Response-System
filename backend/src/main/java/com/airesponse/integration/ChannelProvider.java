package com.airesponse.integration;

import com.airesponse.enums.CommunicationChannel;

public interface ChannelProvider {
    CommunicationChannel channel();
    ChannelDelivery send(String destination, String subject, String content);
}
