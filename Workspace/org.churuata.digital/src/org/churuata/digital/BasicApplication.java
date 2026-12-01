package org.churuata.digital;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

import org.churuata.digital.base.ApplicationDispatcher;
import org.churuata.digital.base.AuthenticationDispatcher;
import org.churuata.digital.base.Dispatcher;
import org.churuata.digital.base.TokenManager;
import org.churuata.digital.core.IChuruataContext;
import org.churuata.digital.entries.BasicEntryPoint;
import org.churuata.digital.session.SessionStore;
import org.condast.commons.data.user.ILoginUser;
import org.condast.commons.jpa.authentication.core.AuthenticationEvent;
import org.condast.commons.jpa.authentication.core.IAuthenticationEntryPoint;
import org.condast.commons.jpa.authentication.core.IAuthenticationListener;
import org.condast.commons.jpa.authentication.http.IDomainProvider;
import org.condast.commons.number.NumberUtils;
import org.condast.commons.strings.StringStyler;
import org.condast.commons.strings.StringUtils;
import org.condast.commons.ui.widgets.entry.IDataEntryPoint;
import org.condast.js.commons.rwt.ErrorEntryPoint;
import org.eclipse.rap.rwt.RWT;
import org.eclipse.rap.rwt.application.Application;
import org.eclipse.rap.rwt.application.Application.OperationMode;
import org.eclipse.rap.rwt.application.ApplicationConfiguration;
import org.eclipse.rap.rwt.application.EntryPoint;
import org.eclipse.rap.rwt.application.EntryPointFactory;
import org.eclipse.rap.rwt.client.WebClient;
import org.eclipse.rap.rwt.client.service.StartupParameters;

public class BasicApplication implements ApplicationConfiguration {

	private static final String S_RAP_ENTRY_TITLE = "RAP ENTRY";
	private static final String S_RAP_ENTRY_BASE = "/rap";
	private static final String S_RAP_ENTRY_THEME = "rap-entry.theme";
	private static final String S_CHURUATA_THEME = "churuata.theme";
	private static final String S_THEME_CSS = "themes/theme.css";

	private Logger logger = Logger.getLogger( this.getClass().getName());

	public void configure(Application application) {
		application.addStyleSheet( S_RAP_ENTRY_THEME, S_THEME_CSS );
		application.setOperationMode( OperationMode.SWT_COMPATIBILITY );

		String domain = S_RAP_ENTRY_BASE; 		
		Map<String, String> properties = new HashMap<>();
		properties.put(WebClient.PAGE_TITLE, S_RAP_ENTRY_TITLE );
		properties.put( WebClient.THEME_ID, S_RAP_ENTRY_THEME );
		ChuruataEntryPointFactory factory = new ChuruataEntryPointFactory();
		application.addEntryPoint( domain, factory, properties);	
		
		//Add las caminantas
		properties = new HashMap<String, String>();
		properties.put(WebClient.PAGE_TITLE, IChuruataContext.S_CAMINANTES_TITLE);
		properties.put( WebClient.THEME_ID, S_CHURUATA_THEME );
		application.addEntryPoint( IChuruataContext.S_CAMINANTES_PATH, BasicEntryPoint.class, properties);
	}
	
	private class ChuruataEntryPointFactory  implements EntryPointFactory{

		public static final String S_PARAMETER_PATH = "path";

		public ChuruataEntryPointFactory() {
			super();
		}

		@SuppressWarnings({ "unchecked" })
		@Override
		public EntryPoint create() {
			//if(!checkAccess())
			//	return new ErrorEntryPoint();

			StartupParameters service = RWT.getClient().getService( StartupParameters.class );
			String path = service.getParameter( S_PARAMETER_PATH );
			if (path == null || path.isBlank())
			   return new ErrorEntryPoint();

			ApplicationDispatcher dispatcher = ApplicationDispatcher.getInstance();	
			EntryPoint entryPoint = dispatcher.getEntryPoint( path );
			if( entryPoint != null ) {
				if( entryPoint instanceof IAuthenticationEntryPoint) {
					IAuthenticationEntryPoint aep = (IAuthenticationEntryPoint)entryPoint;
					aep.addAuthenticationListener(listener);
				}
				return entryPoint;
			}

			//entryPoint = page.getEntryPoint();
			if( entryPoint instanceof IDataEntryPoint ) {
				IDataEntryPoint<SessionStore> ae = (IDataEntryPoint<SessionStore>) entryPoint;
			}
			return entryPoint;
		}	
	}

	private IAuthenticationListener listener = new IAuthenticationListener() {

		@Override
		public void notifyLoginChanged(AuthenticationEvent event) {
			long token = event.getToken();
			AuthenticationDispatcher dispatcher = AuthenticationDispatcher.getInstance();
			ILoginUser user = null;
			String next = IChuruataContext.S_CHURUATA_HOME_URL;
			switch( event.getEvent()){
			case REGISTER:
			case LOGIN:
				user = event.getUser();
				dispatcher.addUser(token, user);
				
				Dispatcher d = Dispatcher.getInstance();
				IDomainProvider<SessionStore> dp = d.getDomain(user.getId(), user.getSecurity());
				if( dp == null )
					break;
				token = dp.getToken();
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
		}		
	};

	private static boolean checkAccess() {
		StartupParameters service = RWT.getClient().getService( StartupParameters.class );
		String tokenstr = service.getParameter(StringStyler.xmlStyleString( TokenManager.S_TOKEN));
		long token = -1;
		if(StringUtils.isEmpty(tokenstr) || !NumberUtils.isStringNumeric(tokenstr))
			return false;
		
		token = Long.parseLong(tokenstr);
		TokenManager manager = TokenManager.getInstance();
		return ( manager.check(token));
	}

}
