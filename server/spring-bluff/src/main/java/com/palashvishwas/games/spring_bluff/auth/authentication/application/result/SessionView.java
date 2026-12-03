package com.palashvishwas.games.spring_bluff.auth.authentication.application.result;

import com.palashvishwas.games.spring_bluff.identity.user.application.result.UserView;

public record SessionView(UserView user) {
}
