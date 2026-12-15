package org.churuata.digital.organisation.core;

import javax.persistence.EntityManager;

import org.churuata.digital.core.data.ChuruataOrganisationData;
import org.churuata.digital.organisation.core.OrganisationEntries.Pages;
import org.condast.commons.jpa.authentication.http.IDomainProvider;
import org.condast.commons.jpa.authentication.session.ISessionStore;
import org.condast.commons.jpa.na.data.AddressData;
import org.condast.commons.jpa.persistence.service.AbstractPersistencyService;
import org.condast.commons.jpa.persistence.service.IPersistenceService;
import org.condast.commons.messaging.core.util.NodeData;
import org.condast.commons.project.IConfig;
import org.eclipse.rap.rwt.client.service.StartupParameters;

public class Dispatcher extends AbstractPersistencyService implements IPersistenceService<EntityManager>{

	public static final String S_CHURUATA = "churuata";

	//Needs to be the same as in the persistence.xml file
	private static final String S_CHURUATA_SERVICE_ID = "org.churuata.digital.authentication"; 
	private static final String S_CHURUATA_SERVICE = "Churuata Digital Authentication Service"; 

	private static Dispatcher service = new Dispatcher();
	
	private Dispatcher(  ) {
		super( S_CHURUATA_SERVICE_ID, S_CHURUATA_SERVICE );
	}

	public static Dispatcher getInstance(){
		return service;
	}

	public IConfig getConfig() {
		// TODO Auto-generated method stub
		return null;
	}

	public static void jump(Pages create, long token) {
		// TODO Auto-generated method stub
		
	}

	public static IDomainProvider<ISessionStore<NodeData<ChuruataOrganisationData, AddressData>>> getDomainProvider(
			StartupParameters service2) {
		// TODO Auto-generated method stub
		return null;
	}

	public static IDomainProvider<ISessionStore<ChuruataOrganisationData>> createDomain() {
		// TODO Auto-generated method stub
		return null;
	}
}