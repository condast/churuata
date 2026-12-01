package org.churuata.digital.base;

import java.io.Closeable;
import java.io.IOException;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;

import org.churuata.digital.core.IChuruataContext;
import org.condast.commons.Utils;
import org.condast.commons.project.IConfig;
import org.condast.commons.project.IProjectFolderUtils;
import org.condast.js.commons.rwt.IEntryPage;
import org.condast.js.commons.rwt.IRapApplicationProvider;
import org.eclipse.rap.rwt.application.Application;
import org.eclipse.rap.rwt.application.EntryPoint;

public class ApplicationDispatcher implements IRapApplicationProvider, Closeable{

	public static final String S_WRN_PAGE_ALREADY_EXISTS = "WARNING: The page already exists: ";
	private String domain;
	
	private Collection<IRapApplicationProvider> providers;
	
	private IConfig config;
	
	private IProjectFolderUtils utils;
	
	private static ApplicationDispatcher dispatcher = new ApplicationDispatcher();

	private Logger logger = Logger.getLogger( this.getClass().getName());
	
	private ApplicationDispatcher() {
		super();
		this.providers = new HashSet<>();
	}

	public static ApplicationDispatcher getInstance() {
		return dispatcher;
	}

	public IConfig getConfig() {
		return config;
	}

	public void setConfig(IConfig config) {
		this.config = config;
	}

	public IProjectFolderUtils getUtils() {
		return utils;
	}

	public void setUtils(IProjectFolderUtils utils) {
		this.utils = utils;
	}

	public boolean isEmpty() {
		return Utils.assertNull(providers);
	}
	
	public boolean addProviders(IRapApplicationProvider provider) {
		boolean retval = false;
		if(( provider == null) || ( this.providers.contains(provider)))
			return retval;
		Set<IEntryPage> pages = provider.getPages();
		retval = true;
		for( IEntryPage page: pages ) {
			page.setDomain( IChuruataContext.S_CHURUATA_CONTEXT);
			if( !hasPage(page))
				continue;
			logger.warning(S_WRN_PAGE_ALREADY_EXISTS + page.toPath());		
			retval = false;
		}
		
		this.providers.add(provider);
		return retval;
	}

	public String getDomain() {
		return domain;
	}

	public void setDomain(String domain) {
		this.domain = domain;
	}

	protected boolean hasPage( IEntryPage page) {
		for( IRapApplicationProvider p: this.providers ){ 
			Set<String> pages = new TreeSet<>();
			p.getPages().forEach( pg -> pages.add(pg.toPath()));
			if( pages.contains( page.toPath() ))
				return true;
		};
		return false;
	}

	@Override
	public Set<IEntryPage> getPages() {
		Set<IEntryPage> set = new HashSet<>();
		this.providers.forEach( p -> { 
			Set<IEntryPage> pages = p.getPages();
			pages.forEach( ps -> {
				if( ps != null ) set.add( ps);
			});
		});
		return set;
	}

	@Override
	public void configure(String domain, Application application) {
		this.providers.forEach( rap->rap.configure(domain, application));
	}

	@Override
	public boolean hasEntryPoint(String page) {
		for( IRapApplicationProvider p: this.providers ) {
			EntryPoint e = p.getEntryPoint( page );
			if( e != null)
				return true;
		}
		return false;
	}

	@Override
	public EntryPoint getEntryPoint(String page) {
		for( IRapApplicationProvider p: this.providers ) {
			EntryPoint e = p.getEntryPoint( page );
			if( e != null)
				return e;
		}
		return null;
	}

	@Override
	public void close() throws IOException {
		this.providers.clear();
	}
}