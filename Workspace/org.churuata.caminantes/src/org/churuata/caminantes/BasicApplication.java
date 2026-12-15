package org.churuata.caminantes;

import java.util.HashMap;
import java.util.Map;

import org.churuata.caminantes.entries.BannerEntryPoint;
import org.churuata.caminantes.entries.BasicEntryPoint;
import org.condast.js.commons.rap.NamedApplicationConfiguration;
import org.eclipse.rap.rwt.application.Application;
import org.eclipse.rap.rwt.application.Application.OperationMode;
import org.eclipse.rap.rwt.client.WebClient;
import org.osgi.service.component.annotations.Component;


//Workaround to enable access in Karaf
@Component(
	    name = "contribution",
	    service = NamedApplicationConfiguration.class,
	    property = {
	    		 "contextName=wph2017"
})
public class BasicApplication implements NamedApplicationConfiguration {

	public static final String S_CHURUATA_VARIANT = "churuata";

    public void configure(Application application) {
        Map<String, String> properties = new HashMap<String, String>();
        properties.put(WebClient.PAGE_TITLE, "Los Caminantes");
		application.setOperationMode( OperationMode.SWT_COMPATIBILITY );
        application.addEntryPoint("/banner", BannerEntryPoint.class, properties);
        application.addEntryPoint("/home", BasicEntryPoint.class, properties);
    }

}
