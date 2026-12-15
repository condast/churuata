package org.churuata.digital.organisation.core;

import java.util.concurrent.TimeUnit;

import org.churuata.digital.core.IChuruataContext;
import org.condast.commons.jpa.authentication.session.ISessionStore;
import org.condast.commons.project.IConfig;
import org.condast.commons.ui.player.PlayerImages;
import org.eclipse.rap.rwt.RWT;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.SelectionAdapter;
import org.eclipse.swt.events.SelectionEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Group;

public abstract class AbstractWizardEntryPoint<C extends Composite, D extends Object> extends AbstractChuruataEntryPoint<D> {
	private static final long serialVersionUID = 1L;

	private C composite;
	private Button btnNext;
	private String title;

	private D data = null;
	
	private Group buttonBar;
	private boolean includeButton;

	protected AbstractWizardEntryPoint( String title ) {
		this( title, true);
	}

	public AbstractWizardEntryPoint( String title, boolean includeButton) {
		super();
		this.title = title;
		this.includeButton = includeButton;
	}
	
	protected abstract C onCreateComposite( Composite parent, int style );

	protected void onSetupButtonBar( Group buttonBar ) {
		//DEFAULT NOTHING
	}

	protected abstract void onButtonPressed( D data, ISessionStore<D> store );

	@Override
	protected org.eclipse.swt.widgets.Composite createComposite(org.eclipse.swt.widgets.Composite parent) {
		parent.setLayout(new GridLayout( 1, false ));
		composite = onCreateComposite( parent, SWT.NONE);
		if( composite != null ) {
			composite.setData( RWT.CUSTOM_VARIANT, IChuruataContext.S_CHURUATA );
			composite.setLayoutData( new GridData(SWT.FILL, SWT.FILL, true, true));
		}
		
		buttonBar = new Group( parent, SWT.NONE );
		buttonBar.setText(title + ":");
		buttonBar.setLayout( new GridLayout(5, false ));
		buttonBar.setData( RWT.CUSTOM_VARIANT, IChuruataContext.S_CHURUATA );
		buttonBar.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, false));

		if( this.includeButton) {
			btnNext = new Button(buttonBar, SWT.NONE);
			btnNext.setEnabled(false);
			btnNext.setLayoutData(new GridData(SWT.FILL, SWT.FILL, false, true));
			btnNext.setImage( PlayerImages.getImage( PlayerImages.Images.NEXT));
			btnNext.addSelectionListener( new SelectionAdapter(){
				private static final long serialVersionUID = 1L;

				@Override
				public void widgetSelected(final SelectionEvent e) {
					try{
						ISessionStore<D> store = getSessionStore();
						onButtonPressed(data, store);
					}
					catch( Exception ex ){
						ex.printStackTrace();
					}
					super.widgetSelected(e);
				}
			});
		}
		onSetupButtonBar(buttonBar);
		return composite;
	}

	protected abstract boolean onPostProcess( String context, D data, ISessionStore<D> store );

	@Override
	protected boolean postProcess( Composite parent) {
		Dispatcher dispatcher = Dispatcher.getInstance();
		IConfig config = dispatcher.getConfig();
		String context = config.getServerContext();
		ISessionStore<D> store = getSessionStore();
		if( !onPostProcess(context, data, store))
			return false;
		return super.postProcess(parent);
	}

	protected Button getBtnNext() {
		return btnNext;
	}
	
	@Override
	protected void createTimer(boolean create, int nrOfThreads, TimeUnit unit, int startTime, int rate) {
		super.createTimer(true, nrOfThreads, unit, startTime, 10000);
	}

	@Override
	protected boolean handleSessionTimeout(boolean reload) {
		ISessionStore<D> store = super.getSessionStore();
		store.setLoginUser(null);
		return super.handleSessionTimeout(reload);
	}
}
