package org.churuata.digital.organisation.entries.admin;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.logging.Logger;

import javax.servlet.http.HttpSession;

import org.churuata.digital.organisation.core.OrganisationEntries;
import org.churuata.digital.organisation.core.OrganisationEntries.Pages;
import org.churuata.digital.core.IChuruataContext;
import org.churuata.digital.core.rest.IRestPages;
import org.churuata.digital.organisation.core.AbstractWizardEntryPoint;
import org.churuata.digital.organisation.core.Dispatcher;
import org.churuata.digital.ui.admin.AdminTableViewer;
import org.condast.commons.data.user.AdminData;
import org.condast.commons.data.user.IAdmin;
import org.condast.commons.data.user.ILoginUser;
import org.condast.commons.data.util.LoginData;
import org.condast.commons.jpa.authentication.http.IDomainProvider;
import org.condast.commons.jpa.authentication.session.ISessionStore;
import org.condast.commons.jpa.messaging.AbstractHttpRequest;
import org.condast.commons.jpa.messaging.ResponseEvent;
import org.condast.commons.ui.controller.EditEvent;
import org.condast.commons.ui.controller.IEditListener;
import org.eclipse.rap.rwt.RWT;
import org.eclipse.rap.rwt.client.service.StartupParameters;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

public class AdminEntryPoint extends AbstractWizardEntryPoint<AdminTableViewer, LoginData>{
	private static final long serialVersionUID = 1L;

	public static final String S_ADMIN = "Administration";

	private AdminTableViewer adminTableViewer;

	private IEditListener<LoginData> listener = e->onOrganisationEvent(e);

	private WebController controller;
	
	private Logger logger = Logger.getLogger(this.getClass().getName());

	
	public AdminEntryPoint() {
		super(S_ADMIN);
	}

	@Override
	protected ISessionStore<LoginData> createSessionStore() {
		StartupParameters service = RWT.getClient().getService( StartupParameters.class );
		IDomainProvider<?> domain = null;//Dispatcher.getDomainProvider( service );
		return null;// ( domain == null )= null;//: (SessionStore) domain.getData();
	}

	@Override
	protected void onButtonPressed(LoginData data, ISessionStore<LoginData> store) {
		// NOTHING; No Button
	}

	@Override
	protected AdminTableViewer onCreateComposite(Composite parent, int style) {
		adminTableViewer = new AdminTableViewer(parent, SWT.NONE );
		adminTableViewer.setData( RWT.CUSTOM_VARIANT, IChuruataContext.S_CHURUATA );
		adminTableViewer.setLayoutData( new GridData( SWT.FILL, SWT.FILL, true, true ));
		adminTableViewer.addEditListener(listener);
		return adminTableViewer;
	}

	@Override
	protected boolean onPostProcess(String context, LoginData data, ISessionStore<LoginData> store) {
		controller = new WebController( store.getLoginUser());
		controller.setInput(context, IRestPages.Pages.ADMIN.toPath());
		controller.getAll( IAdmin.Roles.UNKNOWN);
		return true;
	}

	protected void onOrganisationEvent( EditEvent<LoginData> event ) {
		ISessionStore<LoginData> store = super.getSessionStore();
		switch( event.getType()) {
		case SELECTED:
			HttpSession session = RWT.getUISession().getHttpSession();
			session.setAttribute(AdminData.Parameters.LOGIN_USER.name(), event.getData());
			Dispatcher.jump( Pages.EDIT_ADMIN, store.getToken());
			break;
		case DELETE:
			controller.removeAll(event.getBatch());
			break;
		default:
			break;
		}
	}

	@Override
	public void close() {
		this.adminTableViewer.removeEditListener(listener);
		super.close();
	}


	private class WebController extends AbstractHttpRequest<AdminData.Requests>{
		
		private ILoginUser user;
		
		public WebController( ILoginUser user ) {
			super();
			this.user = user;
		}

		public void setInput(String context, String path) {
			super.setContextPath(context + path);
		}

		public void getAll( IAdmin.Roles role ) {
			Map<String, String> params = super.getParameters();
			params.put( LoginData.Parameters.USER_ID.toString(), String.valueOf( user.getId()));
			params.put( LoginData.Parameters.SECURITY.toString(), String.valueOf( user.getSecurity()));
			params.put( AdminData.Parameters.ROLE.toString(), role.name());
			try {
				sendGet(AdminData.Requests.GET_ALL, params );
			} catch (IOException e) {
				logger.warning(e.getMessage());
			}
		}

		public void removeAll( Collection<LoginData> admins ) {
			Map<String, String> params = super.getParameters();
			params.put( LoginData.Parameters.USER_ID.toString(), String.valueOf( user.getId()));
			params.put( LoginData.Parameters.SECURITY.toString(), String.valueOf( user.getSecurity()));
			Gson gson = new Gson();
			String data = gson.toJson( AdminData.getIDsFromlogin(admins), long[].class );
			try {
				sendDelete(AdminData.Requests.REMOVE_ADMINS, params );
			} catch (IOException e) {
				logger.warning(e.getMessage());
			}
		}

		@Override
		protected String onHandleResponse(ResponseEvent<AdminData.Requests> event) throws IOException {
			try {
				Gson gson = new Gson();
				switch( event.getRequest()){
				case GET_ALL:
					LoginData[] data = gson.fromJson(event.getResponse(), LoginData[].class);
					adminTableViewer.setInput( Arrays.asList(data));
					break;
				default:
					break;
				}
			} catch (JsonSyntaxException e) {
				e.printStackTrace();
			}
			finally {
			}
			return null;
		}

		@Override
		protected void onHandleResponseFail(HttpStatus status, ResponseEvent<AdminData.Requests> event) throws IOException {
			super.onHandleResponseFail(status, event);
		}	
	}
}