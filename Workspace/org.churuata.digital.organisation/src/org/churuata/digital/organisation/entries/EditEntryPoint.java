package org.churuata.digital.organisation.entries;

import java.util.concurrent.TimeUnit;

import org.churuata.digital.organisation.core.OrganisationEntries;
import org.churuata.digital.core.data.ChuruataOrganisationData;
import org.churuata.digital.core.data.ProfileData;
import org.churuata.digital.organisation.core.Dispatcher;
import org.churuata.digital.ui.views.EditChuruataComposite;
import org.condast.commons.data.latlng.LatLng;
import org.condast.commons.data.user.ILoginUser;
import org.condast.commons.jpa.authentication.session.ISessionStore;
import org.condast.commons.project.IConfig;
import org.condast.commons.ui.controller.EditEvent;
import org.condast.js.commons.ui.utils.RWTUtils;
import org.condast.js.commons.ui.widgets.entry.AbstractRestEntryPoint;
import org.eclipse.rap.rwt.RWT;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;

public class EditEntryPoint extends AbstractRestEntryPoint<ISessionStore<ProfileData>>{
	private static final long serialVersionUID = 1L;

	public static final String S_PAGE = "page";

	public static final String S_CHURUATA = "churuata";

	public static final String S_ERR_NO_VESSEL = "No Vessel has been found.";	

	private EditChuruataComposite editComposite;
	
	/**
	 * Slow down start time a bit in order to let the browser find the location
	 * @param startTime
	 * @param rate
	 */
	public EditEntryPoint() {
		super( S_CHURUATA, 3*DEFAULT_SCHEDULE, DEFAULT_SCHEDULE);
	}

	@Override
	protected boolean prepare(Composite parent) {
		ISessionStore<ProfileData> store = getData();
		if( store == null )
			return false;
		ILoginUser user = store.getLoginUser();
		if ( user == null )
			return false;
		return true;
	}
	
	@Override
	protected Composite createComposite(Composite parent) {
		parent.setLayout( new FillLayout());
		editComposite = new EditChuruataComposite(parent, SWT.NONE );
		editComposite.setData( RWT.CUSTOM_VARIANT, S_CHURUATA );
		editComposite.addEditListener( e->onRegistrationCompleted(e));
		return editComposite;
	}

	@Override
	protected boolean postProcess(Composite parent) {
		Dispatcher dispatcher = Dispatcher.getInstance();
		IConfig config = dispatcher.getConfig();
		String context = config.getServerContext();
		ISessionStore<ProfileData> store = getData();

		ILoginUser user = store.getLoginUser();
		editComposite.setInput(context, user );
		return true;
	}
	
	protected void onRegistrationCompleted( EditEvent<ChuruataOrganisationData> event ) {
		LatLng data = event.getData().getLocation();
		ISessionStore<ProfileData> store = getData();
		switch( event.getType()) {
		case COMPLETE:
			RWTUtils.redirect(OrganisationEntries.Pages.READY.toPath());
			break;
		case CHANGED:
			store.setSelected( data);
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
			ISessionStore<ProfileData> store = getData();
			if(( store == null ) || ( store.getLoginUser() == null ))
				return;
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	@Override
	protected void handleSessionTimeout(boolean reload) {
		ISessionStore<ProfileData> store = super.getData();
		store.setLoginUser(null);
		super.handleSessionTimeout(reload);
	}

	@Override
	public void close() {
		this.editComposite.removeEditListener(e->onRegistrationCompleted(e));
		super.close();
	}
}