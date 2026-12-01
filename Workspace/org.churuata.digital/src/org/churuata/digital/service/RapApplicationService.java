package org.churuata.digital.service;

import java.util.List;

import org.churuata.digital.base.ApplicationDispatcher;
import org.condast.commons.Utils;
import org.condast.commons.io.IOUtils;
import org.condast.js.commons.rwt.IRapApplicationProvider;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;
import org.osgi.service.component.annotations.ReferencePolicyOption;

@Component()
public class RapApplicationService {

	@Reference(
			cardinality = ReferenceCardinality.MULTIPLE,
			policy = ReferencePolicy.STATIC,
			policyOption = ReferencePolicyOption.GREEDY
			)
	private List<IRapApplicationProvider> providers;

	private static ApplicationDispatcher dispatcher = ApplicationDispatcher.getInstance();

	public RapApplicationService() {
		super();
	}
	
	public boolean isEmpty() {
		return ( dispatcher != null ) && !dispatcher.isEmpty();
	}

	@Activate
	public void activate() {
		if( Utils.assertNull(providers))
			return;
		this.providers.forEach( p -> dispatcher.addProviders(p));		
	}	
	
	@Deactivate
	public void deactivate() {
		IOUtils.close( dispatcher );
		this.providers.clear();
	}
}
