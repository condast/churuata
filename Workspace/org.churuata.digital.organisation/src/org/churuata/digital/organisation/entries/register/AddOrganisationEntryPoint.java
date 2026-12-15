package org.churuata.digital.organisation.entries.register;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import org.churuata.digital.core.data.ChuruataOrganisationData;
import org.churuata.digital.core.data.ProfileData;
import org.churuata.digital.core.rest.IRestPages;
import org.churuata.digital.organisation.core.AbstractChuruataEntryPoint;
import org.churuata.digital.organisation.core.Dispatcher;
import org.churuata.digital.ui.image.ChuruataImages;
import org.condast.commons.data.user.ILoginUser;
import org.condast.commons.data.util.LoginData;
import org.condast.commons.jpa.authentication.http.IDomainProvider;
import org.condast.commons.jpa.authentication.session.ISessionStore;
import org.condast.commons.jpa.messaging.AbstractHttpRequest;
import org.condast.commons.jpa.messaging.ResponseEvent;
import org.condast.commons.jpa.na.data.ContactPersonData;
import org.condast.commons.jpa.na.profile.IProfileData;
import org.condast.commons.jpa.ui.na.person.PersonComposite;
import org.condast.commons.project.IConfig;
import org.condast.commons.ui.controller.EditEvent;
import org.condast.commons.ui.controller.IEditListener;
import org.eclipse.rap.rwt.RWT;
import org.eclipse.rap.rwt.client.service.StartupParameters;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Group;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

public class AddOrganisationEntryPoint extends AbstractChuruataEntryPoint<ChuruataOrganisationData>{
	private static final long serialVersionUID = 1L;

	public static final String S_PAGE = "page";

	public static final String S_CHURUATA = "churuata";
	public static final String S_ADD_ACCOUNT = "Add Account";

	private PersonComposite personComposite;
	private Button btnAdd;

	private IEditListener<ContactPersonData> listener = e->onPersonEvent(e);

	private WebController controller;
	
	private Logger logger = Logger.getLogger(this.getClass().getName());

	@Override
	protected ISessionStore<ChuruataOrganisationData> createSessionStore() {
		StartupParameters service = RWT.getClient().getService( StartupParameters.class );
		IDomainProvider<ISessionStore<ChuruataOrganisationData>> domain = null;//Dispatcher.getDomainProvider( service );
		return ( domain == null )? null: domain.getData();
	}

	@Override
	protected boolean onPrepare(ISessionStore<ChuruataOrganisationData> store) {
		return true;
	}

	@Override
	protected Composite createComposite(Composite parent) {
		parent.setLayout( new GridLayout(1,false));
		personComposite = new PersonComposite(parent, SWT.NONE );
		personComposite.setData( RWT.CUSTOM_VARIANT, S_CHURUATA );
		personComposite.setLayoutData( new GridData( SWT.FILL, SWT.FILL, true, true ));
		//personComposite.addEditListener( listener);

		Group group = new Group( parent, SWT.NONE );
		group.setText( S_ADD_ACCOUNT);
		group.setLayout( new GridLayout(5, false ));
		group.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, false));

		ChuruataImages images = ChuruataImages.getInstance();

		btnAdd = new Button(group, SWT.NONE);
		btnAdd.setEnabled(false);
		btnAdd.setLayoutData(new GridData(SWT.FILL, SWT.FILL, false, true));
		btnAdd.setImage( images.getImage( ChuruataImages.Images.ADD));
		btnAdd.addSelectionListener( new SelectionAdapter(){
			private static final long serialVersionUID = 1L;

			@Override
			public void widgetSelected(final SelectionEvent e) {
				try{
					ISessionStore<ChuruataOrganisationData> store = getSessionStore();
					if( store.getData() == null )
						return;
					//controller.update( store.getData());
				}
				catch( Exception ex ){
					ex.printStackTrace();
				}
				super.widgetSelected(e);
			}
		});

		return personComposite;
	}

	@Override
	protected boolean postProcess(Composite parent) {
		if( !super.postProcess(parent))
			return false;
		Dispatcher dispatcher = Dispatcher.getInstance();
		IConfig config = dispatcher.getConfig();
		String context = config.getServerContext();

		ISessionStore<ChuruataOrganisationData> store = getSessionStore();
		ILoginUser user = store.getLoginUser();
		ProfileData profile = null;//store.getData();
		if( profile == null ) {
			profile = null;//new ProfileData( selected );
			//store.setData(profile); 
		}

		controller = new WebController();
		controller.setInput(context, IRestPages.Pages.CONTACT.toPath());
		controller.user = user;
		controller.get();
		return true;
	}

	protected void onPersonEvent( EditEvent<ContactPersonData> event ) {
		ContactPersonData data = null;
		ISessionStore<ChuruataOrganisationData> store = super.getSessionStore();
		switch( event.getType()) {
		case INITIALISED:
			break;
		case CHANGED:
			data = event.getData();
			//store.setProfile(data);
			break;
		case SELECTED:
			data = event.getData();
			//store.setProfile(data);
			//Dispatcher.jump(BasicApplication.Pages.CREATE, store.getToken());
			break;
		case ADDED:
			personComposite.getInput();
			//Dispatcher.jump(BasicApplication.Pages.SERVICES, store.getToken());
			break;
		case COMPLETE:
			data = event.getData();
			ProfileData profile = new ProfileData( data );
			//store.setData(profile);
			btnAdd.setEnabled(( data != null ));
			break;
		default:
			break;
		}
	}

	@Override
	protected void createTimer(boolean create, int nrOfThreads, TimeUnit unit, int startTime, int rate) {
		super.createTimer(true, nrOfThreads, unit, startTime, rate);
	}

	@Override
	protected void handleTimer() {
		try {
			super.handleTimer();
			ISessionStore<ChuruataOrganisationData> store = getSessionStore();
			if(( store == null ) || ( store.getLoginUser() == null ))
				return;
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	@Override
	protected boolean handleSessionTimeout(boolean reload) {
		ISessionStore<ChuruataOrganisationData> store = super.getSessionStore();
		store.setLoginUser(null);
		return super.handleSessionTimeout(reload);
	}
	
	private class WebController extends AbstractHttpRequest<ProfileData.Requests>{
		
		private ILoginUser user;
		
		public WebController() {
			super();
		}

		public void setInput(String context, String path) {
			super.setContextPath(context + path);
		}

		public void get() {
			Map<String, String> params = super.getParameters();
			try {
				params.put(LoginData.Parameters.USER_ID.toString(), String.valueOf( user.getId()));
				params.put(LoginData.Parameters.SECURITY.toString(), String.valueOf( user.getSecurity() ));
				sendGet(ProfileData.Requests.GET_PROFILE, params );
			} catch (IOException e) {
				logger.warning(e.getMessage());
			}
		}

		public void update( IProfileData person ) {
			Map<String, String> params = new HashMap<>();
			try {
				if( person == null )
					return;
				params.put(LoginData.Parameters.USER_ID.toString(), String.valueOf( user.getId()));
				params.put(LoginData.Parameters.SECURITY.toString(), String.valueOf( user.getSecurity() ));
				Gson gson = new Gson();
				String str = gson.toJson( person, ProfileData.class);
				sendPut(ProfileData.Requests.UPDATE_PERSON, params, str );
			} catch (IOException e) {
				logger.warning(e.getMessage());
			}
		}

		@Override
		protected String onHandleResponse(ResponseEvent<ProfileData.Requests> event) throws IOException {
			try {
				ISessionStore<ChuruataOrganisationData> store = getSessionStore();
				switch( event.getRequest()){
				case UPDATE_PERSON:
					//Dispatcher.redirect(Entries.Pages.ACTIVE, store.getToken());
					break;
				case GET_PROFILE:					
					Gson gson = new Gson();
					ProfileData profile = gson.fromJson(event.getResponse(), ProfileData.class);
					//personComposite.setInput(profile, true);
					//store.setData(profile);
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
		protected void onHandleResponseFail(HttpStatus status, ResponseEvent<ProfileData.Requests> event) throws IOException {
			super.onHandleResponseFail(status, event);
		}
	
	}

}