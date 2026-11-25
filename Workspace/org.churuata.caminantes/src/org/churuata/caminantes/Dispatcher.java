package org.churuata.caminantes;

import org.condast.commons.project.IConfig;

public class Dispatcher {

	private IConfig config;
	
	private static Dispatcher dispatcher = new Dispatcher();

	private Dispatcher() {
		super();
	}

	public static Dispatcher getInstance() {
		return dispatcher;
	}
	
	public IConfig getConfig() {
		return config;
	}

	public void setConfig(IConfig config) {
		this.config = config;
	}

}
