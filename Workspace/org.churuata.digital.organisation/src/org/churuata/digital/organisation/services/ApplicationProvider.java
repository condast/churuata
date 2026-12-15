package org.churuata.digital.organisation.services;

import java.util.Set;
import java.util.TreeSet;

import org.churuata.digital.organisation.core.OrganisationEntries;
import org.churuata.digital.organisation.core.OrganisationEntries.Pages;
import org.churuata.digital.core.IChuruataContext;
import org.condast.js.commons.rwt.IEntryPage;
import org.condast.js.commons.rwt.IRapApplicationProvider;
import org.eclipse.rap.rwt.application.Application;
import org.eclipse.rap.rwt.application.EntryPoint;
import org.osgi.service.component.annotations.Component;

@Component(service = IRapApplicationProvider.class)
public class ApplicationProvider implements IRapApplicationProvider {

	OrganisationEntries ba = new OrganisationEntries();
	
	private String domain = IChuruataContext.S_CHURUATA;
	
	@Override
	public String getDomain() {
		return domain;
	}

	@Override
	public Set<IEntryPage> getPages() {
		Set<IEntryPage> pages = new TreeSet<>();
		for( Pages page: Pages.values())
			pages.add(page);
		return pages;
	}

	@Override
	public void configure(String domain, Application application) {
	}

	@Override
	public EntryPoint getEntryPoint( String page) {
		Pages pg = Pages.toPage(page);
		return (pg == null )? null: pg.getEntryPoint();
	}

	@Override
	public boolean hasEntryPoint(String page) {
		Pages pg = Pages.toPage(page);
		return (pg == null )?false:( pg.getEntryPoint() != null );
	}

}
