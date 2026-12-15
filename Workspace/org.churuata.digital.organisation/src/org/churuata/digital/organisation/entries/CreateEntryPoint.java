package org.churuata.digital.organisation.entries;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import org.churuata.digital.organisation.core.OrganisationEntries;
import org.churuata.digital.core.data.ChuruataOrganisationData;
import org.churuata.digital.core.data.ChuruataOrganisationData.Requests;
import org.churuata.digital.core.rest.IRestPages;
import org.churuata.digital.organisation.core.AbstractChuruataEntryPoint;
import org.churuata.digital.organisation.core.Dispatcher;
import org.churuata.digital.ui.image.ChuruataImages;
import org.churuata.digital.ui.views.EditChuruataComposite;
import org.condast.commons.data.latlng.LatLng;
import org.condast.commons.data.user.ILoginUser;
import org.condast.commons.jpa.authentication.http.IDomainProvider;
import org.condast.commons.jpa.authentication.session.ISessionStore;
import org.condast.commons.jpa.messaging.AbstractHttpRequest;
import org.condast.commons.jpa.messaging.ResponseEvent;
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

public class CreateEntryPoint extends AbstractChuruataEntryPoint<ChuruataOrganisationData>{
	private static final long serialVersionUID = 1L;

	public static final String S_PAGE = "page";

	public static final String S_CHURUATA = "churuata";

	private EditChuruataComposite editComposite;
	private Button btnAdd;

	private IEditListener<ChuruataOrganisationData> listener = e->onOrganisationEvent(e);

	private WebController controller;
	
	private Logger logger = Logger.getLogger(this.getClass().getName());

	@Override
	protected ISessionStore<ChuruataOrganisationData> createSessionStore() {
		StartupParameters service = RWT.getClient().getService( StartupParameters.class );
		IDomainProvider<ISessionStore<ChuruataOrganisationData>> domain = null;//Dispatcher.getDomainProvider( service );
		return ( domain == null )? null: domain.getData();
	}

	@Override
	protected Composite createComposite(Composite parent) {
		parent.setLayout( new GridLayout(1,false));
		editComposite = new EditChuruataComposite(parent, SWT.NONE );
		editComposite.setData( RWT.CUSTOM_VARIANT, S_CHURUATA );
		editComposite.setLayoutData( new GridData( SWT.FILL, SWT.FILL, true, true ));
		editComposite.addEditListener( listener);

		Group group = new Group( parent, SWT.NONE );
		group.setText("Add Churuata");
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
					//controller.create( store.getOrganisation());
				}
				catch( Exception ex ){
					ex.printStackTrace();
				}
				super.widgetSelected(e);
			}
		});

		return editComposite;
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
		editComposite.setInput(context, user);
		LatLng selected = store.getSelected();
		ChuruataOrganisationData organisation = (ChuruataOrganisationData) store.getOrganisation();
		if( organisation == null ) {
			organisation = new ChuruataOrganisationData( selected );
			//store.setOrganisation(organisation); 
		}
		editComposite.setInput( organisation );

		controller = new WebController();
		controller.setInput(context, IRestPages.Pages.ORGANISATION.toPath());
		controller.user = user;
		return true;
	}

	protected void onOrganisationEvent( EditEvent<ChuruataOrganisationData> event ) {
		LatLng data = null;
		ISessionStore<ChuruataOrganisationData> store = super.getSessionStore();
		switch( event.getType()) {
		case INITIALISED:
			break;
		case CHANGED:
			data = event.getData().getLocation();
			store.setSelected( data);
			break;
		case SELECTED:
			data = event.getData().getLocation();
			store.setSelected( data);
			Dispatcher.jump(OrganisationEntries.Pages.CREATE, store.getToken());
			break;
		case ADDED:
			editComposite.getInput();
			Dispatcher.jump(OrganisationEntries.Pages.SERVICES, store.getToken());
			break;
		case COMPLETE:
			data = event.getData().getLocation();
			store.setSelected( data);
			btnAdd.setEnabled(true);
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
	
	private class WebController extends AbstractHttpRequest<ChuruataOrganisationData.Requests>{
		
		private ILoginUser user;
		
		public WebController() {
			super();
		}

		public void setInput(String context, String path) {
			super.setContextPath(context + path);
		}

		public void create( ChuruataOrganisationData organisation ) {
			Map<String, String> params = new HashMap<>();
			try {
				if( organisation == null )
					return;
				params.put(ChuruataOrganisationData.Parameters.USER_ID.toString(), String.valueOf( user.getId()));
				params.put(ChuruataOrganisationData.Parameters.SECURITY.toString(), String.valueOf( user.getSecurity() ));
				Gson gson = new Gson();
				String str = gson.toJson( organisation, ChuruataOrganisationData.class);
				sendPut(ChuruataOrganisationData.Requests.CREATE, params, str );
			} catch (IOException e) {
				logger.warning(e.getMessage());
			}
		}
		
		@Override
		protected String onHandleResponse(ResponseEvent<ChuruataOrganisationData.Requests> event) throws IOException {
			try {
				switch( event.getRequest()){
				case CREATE:
					ISessionStore<ChuruataOrganisationData> store = getSessionStore();
					Dispatcher.jump(OrganisationEntries.Pages.ACTIVE, store.getToken());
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
		protected void onHandleResponseFail(HttpStatus status, ResponseEvent<Requests> event) throws IOException {
			super.onHandleResponseFail(status, event);
		}
	
	}

}