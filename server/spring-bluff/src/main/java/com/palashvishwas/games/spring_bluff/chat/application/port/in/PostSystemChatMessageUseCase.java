package com.palashvishwas.games.spring_bluff.chat.application.port.in;

import com.palashvishwas.games.spring_bluff.chat.application.command.PostSystemChatMessageCommand;

public interface PostSystemChatMessageUseCase {

	void post(PostSystemChatMessageCommand command);
}
