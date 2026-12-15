package org.churuata.digital;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;

import org.churuata.digital.base.ApplicationDispatcher;
import org.churuata.digital.base.AuthenticationDispatcher;
import org.churuata.digital.base.Dispatcher;
import org.churuata.digital.base.TokenManager;
import org.churuata.digital.core.IChuruataContext;
import org.churuata.digital.session.SessionStore;
import org.condast.commons.data.user.ILoginUser;
import org.condast.commons.jpa.authentication.core.AuthenticationEvent;
import org.condast.commons.jpa.authentication.rap.AbstractNamedAuthenticationApplication;
import org.condast.commons.strings.StringUtils;
import org.condast.commons.ui.widgets.entry.IDataEntryPoint;
import org.condast.js.commons.rap.NamedApplicationConfiguration;
import org.condast.js.commons.rwt.AbstractEntryPage;
import org.condast.js.commons.rwt.IEntryPage;
import org.condast.js.commons.rwt.IRapApplicationProvider;
import org.eclipse.rap.rwt.application.Application;
import org.eclipse.rap.rwt.application.EntryPoint;
import org.eclipse.rap.rwt.client.WebClient;
import org.osgi.service.component.annotations.Component;

//Workaround to enable access in Karaf
@Component(
	    name = "contribution",
	    service = NamedApplicationConfiguration.class,
	    property = {
	    		 "contextName=churuata-entry"
})
public class BasicApplication extends AbstractNamedAuthenticationApplication {

	private static final String S_CHURUATA_THEME = "churuata.theme";

	private Logger logger = Logger.getLogger( this.getClass().getName());

	@Override
	protected void onConfigure(Application application, Map<String, String> properties) {
		properties.put(WebClient.PAGE_TITLE, IChuruataContext.S_CHURUATA_TITLE );

		ApplicationDispatcher dispatcher = ApplicationDispatcher.getInstance();
		dispatcher.addProviders(new EntryProvider());
		
		//Add las caminantas
		properties = new HashMap<String, String>();
		properties.put(WebClient.PAGE_TITLE, IChuruataContext.S_CAMINANTES_TITLE);
		properties.put( WebClient.THEME_ID, S_CHURUATA_THEME );
		application.addEntryPoint( IChuruataContext.S_CAMINANTES_PATH, BasicEntryPoint.class, properties);
	}

	@Override
	protected EntryPoint onCreate(String path) {
		ApplicationDispatcher dispatcher = ApplicationDispatcher.getInstance();	
		EntryPoint entryPoint = dispatcher.getEntryPoint( path );
		if( entryPoint instanceof IDataEntryPoint ) {
			IDataEntryPoint<SessionStore> ae = (IDataEntryPoint<SessionStore>) entryPoint;
		}
		return entryPoint;
	}

	@Override
	protected boolean onCheckAccess(long token) {
		TokenManager manager = TokenManager.getInstance();
		return ( manager.check(token));
	}


	@Override
	protected String onAuthenticationEvent(AuthenticationEvent event) {
		long token = event.getToken();
		AuthenticationDispatcher dispatcher = AuthenticationDispatcher.getInstance();
		ILoginUser user = null;
		String next = IChuruataContext.S_CHURUATA_HOME_URL;
		switch( event.getRequest()){
		case REGISTER:
		case LOGIN:
			user = event.getUser();
			dispatcher.addUser(token, user);				
			next = ( user == null )?IChuruataContext.S_CHURUATA_HOME_URL: IChuruataContext.S_CHURUATA_ACTIVE_URL;
			next += TokenManager.S_TOKEN_ARG + token;
			logger.info("Redirecting; " + next );
			Dispatcher.jump( next, token);
			break;
		case LOGOFF:
			user = dispatcher.remove(token);
			next += TokenManager.S_TOKEN_ARG + token;
			logger.info("Redirecting; " + next );
			Dispatcher.jump( next, token);
			break;
		default:
			break;
		}
		return next;
	}		
	
	private class EntryProvider implements IRapApplicationProvider{

		public enum Pages implements IEntryPage{
			ENTRY;
	
			private IEntryPage page = (IEntryPage) new AbstractEntryPage<Pages>(this){

				@Override
				public EntryPoint getEntryPoint() {
					switch( super.getPage()){
					case ENTRY:
						return new ActiveEntryPoint();
					default:
						return null;
					}
				}
			};

		    @Override
		    public String toPath() {
		        return page.toPath();
		    }

		    @Override
		    public String getTitle() {
		        return page.getTitle();
		    }

			@Override
			public String getDomain() {
				return page.getDomain();
			}

			@Override
			public void setDomain(String domain) {
				page.setDomain(domain);
			}

			@Override
			public EntryPoint getEntryPoint() {
				return this.page.getEntryPoint();
			}

		    @Override
		    public String toString() {
		        return page.toString();
		    }

		    @Override
		    public boolean equals(IEntryPage page) {
		        return this.page.equals(page);
		    }
		    
			public static Pages toPage( String str ) {
				if( StringUtils.isEmpty(str))
					return null;
				for( Pages page: values()) {
					if( page.name().toLowerCase().equals(str.toLowerCase()))
						return page;
				}
				return null;
			}
		}

		@Override
		public String getDomain() {
			return IChuruataContext.S_CHURUATA_CONTEXT;
		}

		@Override
		public void configure(String domain, Application application) {
			// NOTHING
		}

		@Override
		public Set<IEntryPage> getPages() {
			Set<IEntryPage> pages = new TreeSet<>();
			for( Pages page: Pages.values())
				pages.add(page);
			return pages;
		}

		@Override
		public boolean hasEntryPoint(String page) {
			Pages pg = Pages.toPage(page);
			return (pg == null )?false:( pg.getEntryPoint() != null );
		}

		@Override
		public EntryPoint getEntryPoint(String page) {
			Pages pg = Pages.toPage(page);
			return (pg == null )? null: pg.getEntryPoint();
		}
		
	}
}
