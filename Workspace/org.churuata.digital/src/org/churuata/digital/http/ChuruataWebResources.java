package org.churuata.digital.http;

import java.util.logging.Logger;

import org.churuata.digital.core.IChuruataContext;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.http.whiteboard.propertytypes.HttpWhiteboardFilterName;
import org.osgi.service.http.whiteboard.propertytypes.HttpWhiteboardResource;

@Component( service = ChuruataWebResources.class )
@HttpWhiteboardFilterName( ChuruataWebResources.S_FILTER_NAME )
@HttpWhiteboardResource(pattern= "/churuata-resource/*", prefix="/WEB-INF")
public class ChuruataWebResources {
	
	//Needed for Apache Karaf
	protected static final String S_FILTER_NAME = IChuruataContext.S_CHURUATA_RESOURCE + ".static-resource";
	protected static final String S_FILTER_PATTERN = IChuruataContext.S_CHURUATA_RESOURCE + "/*";

	public static final String S_HOME_IMAGE = "/"+ IChuruataContext.S_CHURUATA_RESOURCE +"/images/aquabots.jpg";

	private Logger logger = Logger.getLogger(ChuruataWebResources.class.getName());

	public ChuruataWebResources() {
		logger.info("**** RESOURCES LOADED: " + this.getClass().getName()); 
	}
}
