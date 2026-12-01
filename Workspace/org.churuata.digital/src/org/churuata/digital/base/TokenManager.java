package org.churuata.digital.base;

import org.condast.js.commons.token.AbstractTokenManager;

public class TokenManager extends AbstractTokenManager {

	private static final TokenManager manager = new TokenManager();
	
	public static TokenManager getInstance() {
		return manager;
	}

}
