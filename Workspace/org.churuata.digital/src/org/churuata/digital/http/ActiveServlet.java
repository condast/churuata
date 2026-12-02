package org.churuata.digital.http;

import java.io.IOException;
import java.io.InputStream;
import java.util.Random;
import java.util.logging.Logger;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.churuata.digital.base.ApplicationDispatcher;
import org.churuata.digital.base.AuthenticationDispatcher;
import org.churuata.digital.base.Dispatcher;
import org.churuata.digital.core.IChuruataContext;
import org.condast.commons.data.user.ILoginUser;
import org.condast.commons.jpa.authentication.http.IDomainProvider;
import org.condast.commons.jpa.messaging.IHttpRequest.HttpStatus;
import org.condast.commons.parser.IResourceParser;
import org.condast.commons.strings.StringStyler;
import org.condast.commons.strings.StringUtils;
import org.condast.js.commons.freemarker.IModelListener;
import org.condast.js.commons.freemarker.ModelEvent;
import org.condast.js.commons.freemarker.PropertiesModelLoader;
import org.condast.js.commons.freemarker.TemplateEngine;
import org.condast.js.commons.token.ITokenManager;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ServiceScope;
import org.osgi.service.http.whiteboard.propertytypes.HttpWhiteboardServletName;
import org.osgi.service.http.whiteboard.propertytypes.HttpWhiteboardServletPattern;

import freemarker.template.TemplateException;


@Component(service = Servlet.class,
           scope=ServiceScope.PROTOTYPE
)
@HttpWhiteboardServletName( ActiveServlet.S_SERVLET_NAME )
@HttpWhiteboardServletPattern(ActiveServlet.S_SERVLET_PATTERN)
public class ActiveServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected static final String S_SERVLET_NAME = IChuruataContext.S_CHURUATA + ".active";
	protected static final String S_SERVLET_PATTERN = IChuruataContext.S_CHURUATA_ACTIVE + "/*";

	public static final String S_RESOURCE_FILE = "/resources/active.html";

	private TemplateEngine templateEngine;

	private Logger logger = Logger.getLogger(HomeServlet.class.getName());

	public ActiveServlet() {
		super();
		logger.info("STARTING SERVLET: " + this.getClass().getName()); 
		this.templateEngine = new TemplateEngine( S_SERVLET_NAME );	
		InputStream inp = this.getClass().getResourceAsStream(IChuruataContext.S_CHURUATA_MODEL);
		PropertiesModelLoader loader = new PropertiesModelLoader(IChuruataContext.S_CHURUATA, inp );
		this.templateEngine.addProvider(loader);
		this.templateEngine.createModel();
	}

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {	
		resp.setContentType("text/html; charset=UTF-8");
		String tokenstr = req.getParameter(IDomainProvider.Attributes.TOKEN.toAttribute());
		
		//either enter through the login entry point, or see if login is attempted through a REST call
		long token = -1;
		ILoginUser user = null;
		if( !StringUtils.isEmpty(tokenstr)) {
			token = Long.parseLong(tokenstr);
			AuthenticationDispatcher dispatcher = AuthenticationDispatcher.getInstance();
			user = dispatcher.getUser(token);
		}
		if( user == null ) {
			String userstr = req.getParameter( IDomainProvider.Attributes.USER_ID.toAttribute() );
			String securitystr = req.getParameter( IDomainProvider.Attributes.SECURITY.toAttribute());
			if( !StringUtils.isEmpty(userstr) && !StringUtils.isEmpty( securitystr )) {
				Random random = new Random();
				token = Math.abs( random.nextLong() );
			}
		}
		if( user == null ) {
			resp.setStatus( HttpStatus.UNAUTHORISED.getStatus());
			return;
		}
		logger.info(" Active token: " + token);
		
		resp.setContentType("text/html; charset=UTF-8");
		logger.info("GET: " + this.getClass().getName()); 
			
		HttpSession session = req.getSession();
		this.templateEngine.addListener( new ModelListener(session, token) );
		this.templateEngine.registerModelListener( "menu", new MenuModelListener( token ) );

		logger.info(this.templateEngine.toString());
		try (InputStream input = this.getClass().getResourceAsStream( S_RESOURCE_FILE)) {
			if (input == null)
				throw new IOException("Template not found");

			templateEngine.process(
					"/active.html",
					input,
					resp.getWriter());
		} catch (TemplateException e) {
			e.printStackTrace();
		}
		finally {
			this.templateEngine.clear();
		}
	}

	private class MenuModelListener implements IModelListener {

		private long token;
		
	    public MenuModelListener(long token) {
			super();
			this.token = token;
		}

		@Override
	    public void notifyModelEvent(ModelEvent event) {

	        String[] parts = event.getId().split("\\.", 2);

	        if (parts.length != 2) {
	            event.setValue("");
	            return;
	        }

	        String typestr = StringStyler.styleToEnum(parts[0]);
	        TemplateEngine.MenuItems type = TemplateEngine.MenuItems.valueOf(typestr);
	        String key = StringStyler.styleToEnum(parts[1]);

	        
	        switch (type) {
	        case ITEM:
	            String entry =IChuruataContext.S_CHURUATA_RAP_ENTRY + "/" + key; 
	        	ApplicationDispatcher service =
	                    ApplicationDispatcher.getInstance();
	            event.setValue(service.hasEntryPoint(key)
	                    ? TemplateEngine.getMenuItem(StringStyler.firstUpperCaseString( key), entry, token) : "");
	            break;

	        case FOLDER:
	            event.setValue("");
	            break;
	        case FULL:
	            if (TemplateEngine.S_MENU_LIST.equals(key))
	                event.setValue( Dispatcher.createMenu( token ));
	            break;
	        default:
	            event.setValue("");
	            break;
	        }
	    }
	}
	private class ModelListener implements IModelListener{

		
		HttpSession session ;
		
		private long token;

		protected ModelListener(HttpSession session, long token) {
			super();
			this.token = token;
			this.session = session;
		}

		@Override
		public void notifyModelEvent(ModelEvent event) {
			String key = StringStyler.styleToEnum( event.getId());
			if( IResourceParser.Functions.valueOf(key) == null)
				return;
			StringBuilder builder = new StringBuilder( );
			switch( IResourceParser.Functions.valueOf(key) ) {
			case ENTRY:
				session.setAttribute(IResourceParser.Functions.TOKEN.name(), token);
				builder.append(IChuruataContext.S_CHURUATA_RAP_ENTRY);
				builder.append(ITokenManager.S_TOKEN_ARG);
				builder.append(String.valueOf(token));
				builder.append("&");
				builder.append( IResourceParser.S_PATH);
				builder.append("=");
				builder.append( IResourceParser.Functions.ENTRY);
				event.setValue( builder.toString());
				break;
			case TOKEN:
				session.setAttribute(IResourceParser.Functions.TOKEN.name(), token);
				event.setValue(String.valueOf(token));
				break;
			default:
				break;
			}			
		}	
	}
}
