package org.churuata.digital.core;

public interface IChuruataContext {

	public static final String S_CAMINANTES_TITLE = "Caminantes";
	public static final String S_CAMINANTES_PATH = "/caminantes";

	public static final String S_CHURUATA_TITLE = "Churuata Digital";
	public static final String S_CHURUATA_CONTEXT = "churuata";
	public static final String S_CHURUATA = "/" + S_CHURUATA_CONTEXT;
	
	public static final String S_CHURUATA_HOME = S_CHURUATA_CONTEXT + "/home";
	public static final String S_CHURUATA_HOME_URL = "/" + S_CHURUATA_HOME;
	
	public static final String S_CHURUATA_ACTIVE = S_CHURUATA_CONTEXT + "/active";
	public static final String S_CHURUATA_ACTIVE_URL = "/" + S_CHURUATA_ACTIVE;

	public static final String S_CHURUATA_RESOURCE = "churuata-resource";

	public static final String S_CHURUATA_RAP_ENTRY = S_CHURUATA + "-entry/rap";
	public static final String S_CHURUATA_RAP_ENTRY_FILTER = S_CHURUATA_RAP_ENTRY +"/*";

	public static final String S_CHURUATA_MODEL = "/resources/ChuruataModel.properties";
	String S_CHURUATA_DIGITAL = "Churuata-Digital";
	String S_CHURUATA_RESOURCES = "/resources/index.html";
	String S_HOME = "churuata";


}
