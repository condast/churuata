package org.churuata.digital.http;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.logging.Logger;

import javax.servlet.Servlet;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.churuata.digital.base.ApplicationDispatcher;
import org.churuata.digital.base.TokenManager;
import org.churuata.digital.core.IChuruataContext;
import org.condast.commons.parser.IResourceParser;
import org.condast.commons.strings.StringStyler;
import org.condast.js.commons.freemarker.IModelListener;
import org.condast.js.commons.freemarker.ModelEvent;
import org.condast.js.commons.freemarker.PropertiesModelLoader;
import org.condast.js.commons.freemarker.TemplateEngine;
import org.osgi.framework.FrameworkUtil;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ServiceScope;
import org.osgi.service.http.whiteboard.propertytypes.HttpWhiteboardServletName;
import org.osgi.service.http.whiteboard.propertytypes.HttpWhiteboardServletPattern;

import freemarker.template.TemplateException;

@Component(service = Servlet.class, 
  scope=ServiceScope.PROTOTYPE
)
@HttpWhiteboardServletName( HomeServlet.S_SERVLET_NAME )
@HttpWhiteboardServletPattern(HomeServlet.S_SERVLET_PATTERN)
public class HomeServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected static final String S_SERVLET_NAME = IChuruataContext.S_CHURUATA_CONTEXT + ".home";
	protected static final String S_SERVLET_PATTERN = IChuruataContext.S_CHURUATA + "/*";
	public static final String S_RESOURCE_HOME_FILE = "/resources/home.html";

	private TemplateEngine templateEngine;

	private Logger logger = Logger.getLogger(HomeServlet.class.getName());

	public HomeServlet() { 
		logger.info("STARTING SERVLET: " + this.getClass().getName()); 
		this.templateEngine = new TemplateEngine( S_SERVLET_NAME );	
		InputStream inp = this.getClass().getResourceAsStream(IChuruataContext.S_CHURUATA_MODEL);
		URL url = this.getClass().getResource(IChuruataContext.S_CHURUATA_MODEL);
		
		//Temporary diagnostics
		logger.info("Indymo model URL: " + url);	
		Class<?> clazz = this.getClass();
		logger.info("Resource class: " + clazz.getName());
		logger.info("Resource bundle: " + FrameworkUtil.getBundle(clazz));
		logger.info("Resource URL: " +
				clazz.getResource(IChuruataContext.S_CHURUATA_MODEL));

		PropertiesModelLoader loader = new PropertiesModelLoader(IChuruataContext.S_CHURUATA, inp );
		this.templateEngine.addProvider(loader);
		this.templateEngine.createModel();
	}

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {

		resp.setContentType("text/html; charset=UTF-8");
		logger.info("GET: " + this.getClass().getName()); 
			
		HttpSession session = req.getSession();
		IModelListener ml = new ModelListener(session);
		this.templateEngine.addListener( ml );

		logger.info(this.templateEngine.toString());
		try (InputStream input = this.getClass().getResourceAsStream( S_RESOURCE_HOME_FILE)) {

			if (input == null) {
				throw new IOException("Template not found");
			}

			templateEngine.process(
					"/home.html",
					input,
					resp.getWriter());
		} catch (TemplateException e) {
			e.printStackTrace();
		}
		finally {
			this.templateEngine.removeListener(ml);
		}
	}

	private class ModelListener implements IModelListener{

		HttpSession session ;

		protected ModelListener(HttpSession session) {
			super();
			this.session = session;
		}

		@Override
		public void notifyModelEvent(ModelEvent event) {
			String key = StringStyler.styleToEnum( event.getId());
			switch( IResourceParser.Functions.valueOf(key) ) {
			case TOKEN:
				TokenManager manager = TokenManager.getInstance();
				Long token = manager.request();
				session.setAttribute(IResourceParser.Functions.TOKEN.name(), token);
				event.setValue(String.valueOf(token));
				break;
			case LOGIN:
			    ApplicationDispatcher service = ApplicationDispatcher.getInstance();
			    event.setValue( service.hasEntryPoint(key) ? event.getId() : "");
			    break;
			default:
				break;
			}			
		}	
	}
}
