package com.palashvishwas.games.spring_bluff.chat.application.port.in;

import com.palashvishwas.games.spring_bluff.chat.application.command.SendChatMessageCommand;
import com.palashvishwas.games.spring_bluff.chat.application.result.ChatMessageView;

public interface SendChatMessageUseCase {

	ChatMessageView send(SendChatMessageCommand command);
}
