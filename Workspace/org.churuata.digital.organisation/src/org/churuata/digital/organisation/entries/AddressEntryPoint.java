package org.churuata.digital.organisation.entries;

import java.io.IOException;
import java.util.Map;
import java.util.logging.Logger;

import org.churuata.digital.core.IChuruataContext;
import org.churuata.digital.core.data.ChuruataOrganisationData;
import org.churuata.digital.core.data.ProfileData;
import org.churuata.digital.core.rest.IRestPages;
import org.churuata.digital.organisation.core.AbstractWizardEntryPoint;
import org.churuata.digital.organisation.core.Dispatcher;
import org.churuata.digital.ui.image.ChuruataImages;
import org.churuata.digital.ui.views.ChuruataAddressComposite;

import org.condast.commons.data.user.ILoginUser;
import org.condast.commons.jpa.authentication.http.IDomainProvider;
import org.condast.commons.jpa.authentication.session.ISessionStore;
import org.condast.commons.jpa.messaging.AbstractHttpRequest;
import org.condast.commons.jpa.messaging.ResponseEvent;
import org.condast.commons.jpa.na.data.AddressData;
import org.condast.commons.jpa.na.data.OrganisationData;
import org.condast.commons.jpa.na.profile.IProfileData;
import org.condast.commons.messaging.core.util.NodeData;
import org.condast.commons.ui.controller.EditEvent;
import org.condast.commons.ui.controller.IEditListener;
import org.condast.js.commons.ui.widgets.rwt.JumpController;
import org.condast.js.commons.ui.widgets.rwt.JumpEvent;
import org.eclipse.rap.rwt.RWT;
import org.eclipse.rap.rwt.client.service.StartupParameters;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Group;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

public class AddressEntryPoint extends AbstractWizardEntryPoint<ChuruataAddressComposite,NodeData<ChuruataOrganisationData, AddressData>>{
	private static final long serialVersionUID = 1L;

	public static final String S_ADD_ADDRESS = "Add Address";

	private ChuruataAddressComposite addressComposite;

	private IEditListener<AddressData> listener = e->onOrganisationEvent(e);

	private WebController controller;
	
	private Logger logger = Logger.getLogger(this.getClass().getName());

	
	public AddressEntryPoint() {
		super(S_ADD_ADDRESS);
	}

	@Override
	protected ISessionStore<NodeData<ChuruataOrganisationData, AddressData>> createSessionStore() {
		StartupParameters service = RWT.getClient().getService( StartupParameters.class );
		IDomainProvider<ISessionStore<NodeData<ChuruataOrganisationData, AddressData>>> domain = Dispatcher.getDomainProvider( service );
		return ( domain == null )? null: domain.getData();
	}

	@Override
	protected boolean onPrepare(ISessionStore<NodeData<ChuruataOrganisationData, AddressData>> store) {
		return true;//always true, because this does not require login
	}

	@Override
	protected ChuruataAddressComposite onCreateComposite(Composite parent, int style) {
		parent.setLayout( new GridLayout(1,false));
		addressComposite = new ChuruataAddressComposite(parent, SWT.NONE );
		addressComposite.setData( RWT.CUSTOM_VARIANT, IChuruataContext.S_CHURUATA );
		addressComposite.setLayoutData( new GridData( SWT.FILL, SWT.FILL, true, true ));
		addressComposite.addEditListener( listener);
		return addressComposite;
	}

	@Override
	protected void onSetupButtonBar(Group buttonBar) {
		ChuruataImages images = ChuruataImages.getInstance();
		Button btnOk = getBtnNext();
		btnOk.setImage( images.getImage( ChuruataImages.Images.CHECK));
		super.onSetupButtonBar(buttonBar);
	}

	@Override
	protected boolean onPostProcess(String context, NodeData<ChuruataOrganisationData, AddressData> data, ISessionStore<NodeData<ChuruataOrganisationData, AddressData>> store) {
		ILoginUser user = store.getLoginUser();
		controller = new WebController();
		controller.setInput(context, IRestPages.Pages.ORGANISATION.toPath());
		controller.user = user;
		
		//if( data != null )
		//	store.setOrganisation(data.getData());
		JumpEvent<NodeData<ChuruataOrganisationData, AddressData>> event = super.getEvent();
		if( event != null ) {
			addressComposite.setInput(event.getData().getChild(), true);
		}else {
			IProfileData profile = null;//store.getData();
			addressComposite.setInput(profile.getAddress(), true);
		}
		return true;
	}

	
	@Override
	protected void onButtonPressed(NodeData<ChuruataOrganisationData, AddressData> data, ISessionStore<NodeData<ChuruataOrganisationData, AddressData>> store) {
		try{
			if( store.getData() == null )
				return;
			IProfileData profile = null;//store.getData();
			OrganisationData organisation = store.getOrganisation();
			if( organisation == null ) {
				organisation = (OrganisationData) profile.getOrganisation()[0];
				profile.getAddress().setPrincipal(true);
			}
			controller.setAddress( organisation.getId(), profile.getAddress());
		}
		catch( Exception ex ){
			ex.printStackTrace();
		}
	}

	protected void onOrganisationEvent( EditEvent<AddressData> event ) {
		ISessionStore<NodeData<ChuruataOrganisationData, AddressData>> store = getSessionStore();
		IProfileData profile = null;//store.getData();
		Button btnOk = getBtnNext();
		switch( event.getType()) {
		case CHANGED:
			if( this.addressComposite.checkRequiredFields())
				btnOk.setEnabled(true);
			profile.setAddress(event.getData());
			break;
		case COMPLETE:
			AddressData data = event.getData();
			profile.setAddress(data);
			//store.setProfile(data);
			btnOk.setEnabled((data != null));
			break;
		default:
			break;
		}
	}
	
	private class WebController extends AbstractHttpRequest<ChuruataOrganisationData.Requests>{
		
		private ILoginUser user;
		
		public WebController() {
			super();
		}

		public void setInput(String context, String path) {
			super.setContextPath(context + path);
		}

		public void setAddress( long organisationId, AddressData address) {
			Map<String, String> params = super.getParameters();
			try {
				params.put(ChuruataOrganisationData.Parameters.USER_ID.toString(), String.valueOf( user.getId()));
				params.put(ChuruataOrganisationData.Parameters.SECURITY.toString(), String.valueOf( user.getSecurity() ));
				params.put(ChuruataOrganisationData.Parameters.ORGANISATION_ID.toString(), String.valueOf( organisationId));
				Gson gson = new Gson();
				String data = gson.toJson(address, AddressData.class);
				sendPut(ChuruataOrganisationData.Requests.SET_ADDRESS, params, data );
			} catch (IOException e) {
				logger.warning(e.getMessage());
			}
		}

		@Override
		protected String onHandleResponse(ResponseEvent<ChuruataOrganisationData.Requests> event) throws IOException {
			try {
				ISessionStore<NodeData<ChuruataOrganisationData, AddressData>> store = getSessionStore();
				switch( event.getRequest()){
				case SET_ADDRESS:
					JumpController<ProfileData> jc = new JumpController<>();
					//jc.jump( new JumpEvent<ProfileData>( this, store.getToken(), Pages.ORGANISATION.toPath(), JumpController.Operations.DONE, store.getData()));							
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