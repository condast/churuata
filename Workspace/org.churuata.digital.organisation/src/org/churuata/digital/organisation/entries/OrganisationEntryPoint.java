package org.churuata.digital.organisation.entries;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import org.churuata.digital.organisation.core.OrganisationEntries;
import org.churuata.digital.organisation.core.OrganisationEntries.Pages;
import org.churuata.digital.core.data.ChuruataOrganisationData;
import org.churuata.digital.core.data.ProfileData;
import org.churuata.digital.core.location.IChuruataService;
import org.churuata.digital.core.rest.IRestPages;
import org.churuata.digital.organisation.core.AbstractWizardEntryPoint;
import org.churuata.digital.ui.views.OrganisationComposite;
import org.condast.commons.messaging.core.util.NodeData;
import org.condast.commons.ui.controller.EditEvent;
import org.condast.commons.ui.controller.IEditListener;
import org.condast.commons.ui.image.DashboardImages;
import org.condast.commons.ui.image.IImageProvider.ImageSize;
import org.condast.js.commons.ui.widgets.rwt.JumpController;
import org.condast.js.commons.ui.widgets.rwt.JumpEvent;
import org.condast.js.commons.ui.widgets.rwt.NodeJumpEvent;
import org.condast.commons.data.user.ILoginUser;
import org.condast.commons.data.util.LoginData;
import org.condast.commons.jpa.authentication.http.IDomainProvider;
import org.condast.commons.jpa.authentication.session.ISessionStore;
import org.condast.commons.jpa.messaging.AbstractHttpRequest;
import org.condast.commons.jpa.messaging.ResponseEvent;
import org.condast.commons.jpa.na.data.AddressData;
import org.condast.commons.jpa.na.data.ContactPersonData;
import org.condast.commons.jpa.na.profile.IProfileData;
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
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;

public class OrganisationEntryPoint extends AbstractWizardEntryPoint<OrganisationComposite, ChuruataOrganisationData> {
	private static final long serialVersionUID = 1L;

	public static final String S_ADD_ORGANISATION = "Add Organisation";
	public static final String S_CHURUATA = "Churuata-Digital";

	private OrganisationComposite organisationComposite;
	private Button btnLocate;

	private WebController controller;

	private IEditListener<ChuruataOrganisationData> listener = e->onOrganisationEvent(e);
	private IEditListener<IChuruataService> serviceListener = e->onServiceEvent(e);

	private Logger logger = Logger.getLogger(this.getClass().getName());

	
	public OrganisationEntryPoint() {
		super(S_ADD_ORGANISATION);
	}

	@Override
	protected ISessionStore<ChuruataOrganisationData> createSessionStore() {
		StartupParameters service = RWT.getClient().getService( StartupParameters.class );
		IDomainProvider<ISessionStore<ChuruataOrganisationData>> domain = null;//Dispatcher.getDomainProvider( service );
		return ( domain == null )? null: domain.getData();
	}

	@Override
	protected boolean onPrepare(ISessionStore<ChuruataOrganisationData> store) {
		return true;//always true, because this does not require login
	}

	@Override
	protected OrganisationComposite onCreateComposite(Composite parent, int style) {
        parent.setLayout(new GridLayout( 1, false ));
        organisationComposite = new OrganisationComposite( parent, SWT.NONE);
 		organisationComposite.setData( RWT.CUSTOM_VARIANT, S_CHURUATA );
 		organisationComposite.setLayoutData( new GridData(SWT.FILL, SWT.FILL, true, false));		
		return organisationComposite;
	}

	
	@Override
	protected void onSetupButtonBar(Group buttonBar) {
		btnLocate = new Button(buttonBar, SWT.NONE);
		btnLocate.setLayoutData(new GridData(SWT.FILL, SWT.FILL, false, true));
		btnLocate.setImage( DashboardImages.getImage( DashboardImages.Images.LOCATE, ImageSize.NORMAL));
		btnLocate.addSelectionListener( new SelectionAdapter(){
			private static final long serialVersionUID = 1L;

			@Override
			public void widgetSelected(final SelectionEvent e) {
				try{
					ISessionStore<ChuruataOrganisationData> store = getSessionStore();
					JumpController<NodeData<ChuruataOrganisationData, AddressData>> jc = new JumpController<>();
					ChuruataOrganisationData org = null;//store.getOrganisation();
					jc.jump( new NodeJumpEvent<ChuruataOrganisationData, AddressData>( this, store.getToken(), Pages.LOCATION.toPath(), JumpController.Operations.CREATE, org, org.getAddress()));
				}
				catch( Exception ex ){
					ex.printStackTrace();
				}
				super.widgetSelected(e);
			}
		});
		super.onSetupButtonBar(buttonBar);
	}

	@Override
	protected boolean onPostProcess(String context, ChuruataOrganisationData data, ISessionStore<ChuruataOrganisationData> store) {
		controller = new WebController(context, IRestPages.Pages.ORGANISATION);
		this.organisationComposite.addEditListener(listener);
		this.organisationComposite.addServiceListener(serviceListener);
		
		if( store.getData() != null ) {
			//this.organisationComposite.setInput( store.getOrganisation(), true);
			Button btnNext = super.getBtnNext();
			btnNext.setEnabled(this.organisationComposite.checkRequiredFields());
		}
		return true;
	}

	@Override
	protected void onButtonPressed(ChuruataOrganisationData data, ISessionStore<ChuruataOrganisationData> store) {
		try{
			if( store.getOrganisation() == null )
				return;
			JumpEvent<ChuruataOrganisationData> event = getEvent();
			if(( event != null ) && ( JumpController.Operations.UPDATE.equals(event.getOperation()))) {
				controller.update(store.getLoginUser(), data);
			}else {
				IProfileData person = null;//store.getData();
				//if( store.getData().getId() <= 0 )
				//	controller.register(person.getId(), store.getOrganisation());
				//else {
				//	ILoginUser user = store.getLoginUser();
				//	controller.update(user, store.getOrganisation());
				//}
			}
		}
		catch( Exception ex ){
			ex.printStackTrace();
		}
	}

	protected void onOrganisationEvent( EditEvent<ChuruataOrganisationData> event ) {
		ISessionStore<ChuruataOrganisationData> store = super.getSessionStore();
		IProfileData person = null;//store.getData();

		ChuruataOrganisationData organisation = event.getData();
		organisation.setContact((ContactPersonData) person); 
		switch( event.getType()) {
		case ADDED:
			//store.setOrganisation(organisation);
			JumpController<NodeData<ChuruataOrganisationData, IChuruataService>> jc = new JumpController<>();
			jc.jump( new NodeJumpEvent<ChuruataOrganisationData,IChuruataService>( this, store.getToken(), Pages.SERVICES.toPath(), JumpController.Operations.CREATE, organisation, null));
			break;
		case COMPLETE:
			//store.setOrganisation(organisation);
			Button button = super.getBtnNext();
			button.setEnabled(( event.getData() != null ));
			break;
		default:
			break;
		}
	}

	protected void onServiceEvent( EditEvent<IChuruataService> event ) {
		try {
			ISessionStore<ChuruataOrganisationData> store = super.getSessionStore();
			IChuruataService service = event.getData();
			ILoginUser user = store.getLoginUser();
			switch( event.getType()) {
			case SELECTED:
				//store.setSelectedService(service);
				//store.setOrganisation(null);
				JumpController<NodeData<ChuruataOrganisationData, IChuruataService>> jc = new JumpController<>();
				//jc.jump( new NodeJumpEvent<ChuruataOrganisationData, IChuruataService>( this, store.getToken(), Pages.SERVICES.toPath(), JumpController.Operations.UPDATE, store.getOrganisation(), service));			
				break;
			case DELETE:
				//controller.remove( user, store.getOrganisation(), ServiceData.getIds( event.getBatch() ));
				break;
			default:
				break;
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	
	@Override
	protected void createTimer(boolean create, int nrOfThreads, TimeUnit unit, int startTime, int rate) {
		super.createTimer(true, nrOfThreads, unit, startTime, 10000);
	}

	@Override
	public void close() {
		this.organisationComposite.removeServiceListener(serviceListener);
		this.organisationComposite.removeEditListener(listener);
		super.close();
	}
	
	private class WebController extends AbstractHttpRequest<ChuruataOrganisationData.Requests>{

		public WebController( String context, IRestPages.Pages page) {
			super( context, page.toPath());
		}

		public void register( long personId, ChuruataOrganisationData organisation ) {
			Map<String, String> params = super.getParameters();
			params.put(ProfileData.Parameters.PERSON_ID.toString(), String.valueOf( personId ));
			Gson gson = new Gson();
			String data = gson.toJson(organisation, ChuruataOrganisationData.class);
			try {
				sendPut(ChuruataOrganisationData.Requests.REGISTER, params, data );
			} catch (IOException e) {
				logger.warning(e.getMessage());
			}
		}

		public void update(ILoginUser user, ChuruataOrganisationData organisation) {
			Map<String, String> params = super.getParameters();
			params.put( LoginData.Parameters.USER_ID.toString(), String.valueOf( user.getId()));
			params.put( LoginData.Parameters.SECURITY.toString(), String.valueOf( user.getSecurity() ));
			params.put( ChuruataOrganisationData.Parameters.ORGANISATION_ID.toString(), String.valueOf( organisation.getId() ));
			GsonBuilder builder = new GsonBuilder();
			builder.enableComplexMapKeySerialization();
			Gson gson = builder.create();
			ChuruataOrganisationData temp = new ChuruataOrganisationData(organisation);
			try {
				String data = gson.toJson(temp, ChuruataOrganisationData.class);
				sendPut(ChuruataOrganisationData.Requests.UPDATE, params, data );
			} catch (Exception e) {
				logger.warning(e.getMessage());
			}
		}

		public void remove(ILoginUser user, ChuruataOrganisationData organisation, long[] batch) {
			Map<String, String> params = super.getParameters();
			params.put( LoginData.Parameters.USER_ID.toString(), String.valueOf( user.getId()));
			params.put( LoginData.Parameters.SECURITY.toString(), String.valueOf( user.getSecurity() ));
			params.put( ChuruataOrganisationData.Parameters.ORGANISATION_ID.toString(), String.valueOf( organisation.getId() ));
			Gson gson = new Gson();
			String data = gson.toJson(batch, long[].class);
			try {
				sendDelete(ChuruataOrganisationData.Requests.REMOVE_SERVICES, params );
			} catch (IOException e) {
				logger.warning(e.getMessage());
			}
		}

		@Override
		protected String onHandleResponse(ResponseEvent<ChuruataOrganisationData.Requests> event) throws IOException {
			try {
				ISessionStore<ChuruataOrganisationData> store = getSessionStore();
				Gson gson = new Gson();
				ChuruataOrganisationData data = null;
				JumpController<ChuruataOrganisationData> jc = new JumpController<>();
				switch( event.getRequest()){
				case REGISTER:
					data = gson.fromJson(event.getResponse(), ChuruataOrganisationData.class);
					//store.setOrganisation(data);
					jc.jump( new JumpEvent<ChuruataOrganisationData>( this, store.getToken(), Pages.ACTIVE.toPath(), JumpController.Operations.DONE, data));			
					break;
				case UPDATE:
					data = gson.fromJson(event.getResponse(), ChuruataOrganisationData.class);
					//store.setOrganisation(data);
					jc.jump( new JumpEvent<ChuruataOrganisationData>( this, store.getToken(), Pages.ORGANISATIONS.toPath(), JumpController.Operations.DONE, data));			
					break;
				case REMOVE_SERVICES:
					data = gson.fromJson(event.getResponse(), ChuruataOrganisationData.class);
					//store.setOrganisation(data);
					organisationComposite.setInput(data, true);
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
		protected void onHandleResponseFail(HttpStatus status, ResponseEvent<ChuruataOrganisationData.Requests> event) throws IOException {
			super.onHandleResponseFail(status, event);
		}	
	}
}