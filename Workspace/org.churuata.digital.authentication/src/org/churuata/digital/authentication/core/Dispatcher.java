package org.churuata.digital.authentication.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

import javax.persistence.EntityManager;

import org.churuata.digital.authentication.services.AdminService;
import org.churuata.digital.authentication.services.LoginService;
import org.churuata.digital.core.IChuruataContext;
import org.condast.commons.data.user.IAdmin;
import org.condast.commons.data.user.ILoginUser;
import org.condast.commons.data.util.LoginData;
import org.condast.commons.jpa.authentication.core.AuthenticationEvent;
import org.condast.commons.jpa.authentication.core.IAuthenticationListener;
import org.condast.commons.jpa.persistence.service.AbstractPersistencyService;
import org.condast.commons.jpa.persistence.service.IPersistenceService;
import org.condast.commons.jpa.persistence.service.TransactionManager;
import org.condast.commons.project.IConfig;
import org.condast.commons.strings.StringUtils;

public class Dispatcher extends AbstractPersistencyService implements IPersistenceService<EntityManager>{

	public static final String S_CHURUATA = "churuata";

	//Needs to be the same as in the persistence.xml file
	private static final String S_CHURUATA_SERVICE_ID = "org.churuata.digital.authentication"; 
	private static final String S_CHURUATA_SERVICE = "Churuata Digital Authentication Service"; 

	private static Dispatcher service = new Dispatcher();
	
	private  Set<ILoginUser> users;
	
	private Collection<IAuthenticationListener> listeners;
	
	private Map<Long, LoginData> confirmation;
	
	private IConfig config;

	private Dispatcher(  ) {
		super( S_CHURUATA_SERVICE_ID, S_CHURUATA_SERVICE );
		users = new TreeSet<ILoginUser>();
		this.confirmation = new HashMap<>();
		listeners = new ArrayList<>();
	}

	public static Dispatcher getInstance(){
		return service;
	}

	public IConfig getConfig() {
		return config;
	}

	public void setConfig(IConfig config) {
		this.config = config;
	}

	public IAdmin getAdmin(ILoginUser user) {
		TransactionManager manager = new TransactionManager( this );
		try {
			manager.open();
			String domain = IChuruataContext.S_CHURUATA_CONTEXT;
			AdminService service = new AdminService(domain, this);
			IAdmin admin = service.find(user);
			return admin;
		}
		catch( Exception ex ) {
			ex.printStackTrace();
		}
		finally {
			manager.close();
		}
		return null;
	}

	public void addAuthenticationListener( IAuthenticationListener listener ) {
		this.listeners.add(listener);
	}

	public void removeAuthenticationListener( IAuthenticationListener listener ) {
		this.listeners.remove(listener);		
	}

	protected void notifyListeners( AuthenticationEvent event ) {
		for( IAuthenticationListener listener: this.listeners )
			listener.notifyLoginChanged( event );
	}

	public boolean isRegistered( ILoginUser user ) {
		return this.users.contains( user );
	}

	public boolean addUser( ILoginUser user ){
		boolean found = this.users.contains(user);
		if( found ) {
			notifyListeners( new AuthenticationEvent( this, LoginData.Requests.LOGIN, user, 0l ));
			return false;
		}
		this.users.add( user );
		notifyListeners( new AuthenticationEvent( this, LoginData.Requests.LOGIN, user, 0l ));
		return true;
	}
	
	public boolean removeUser( ILoginUser user ) {
		boolean result = this.users.remove( user );
		notifyListeners( new AuthenticationEvent( this, LoginData.Requests.LOGOFF, user, 0l ));
		return result;
	}

	public ILoginUser getUser( long id ) {
		for( ILoginUser user: this.users ) {
			if( user.getId() == id )
				return user;
		}
		return null;
	}

	public ILoginUser getUserFromSecurity( long security) {
		for( ILoginUser user: this.users ) {
			if( user.getSecurity() == security)
				return user;
		}
		return null;
	}

	public boolean isRegistered( long loginId ) {
		LoginService service = new LoginService( this );
		ILoginUser user = service.find( loginId );
		return ( user != null );
	}

	public boolean isLoggedIn(long loginId) {
		for( ILoginUser user: this.users ) {
			if( user.getId() == loginId )
				return true;
		}
		return ( loginId <= 0);
	}

	public boolean isLoggedIn(long loginId, long security) {
		for( ILoginUser user: this.users ) {
			if(( user.getId() == loginId ) && ( user.getSecurity() == security ))
				return true;
		}
		return ( loginId <= 0);
	}

	public ILoginUser getLoginUser(long loginId, long security ) {
		for( ILoginUser user: this.users) {
			if( user.getId() == loginId )
				return user;
		}
		return null;
	}

	public boolean hasLoginUser( String userName, long security ) {
		if( StringUtils.isEmpty(userName))
			return false;
		for( ILoginUser user: this.users) {
			if( userName.equals( user.getUserName()) && ( user.getSecurity() - security ) == 0) 
				return true;
		}
		return false;
	}

	public Map<Long, String> getUserNames( Collection<Long> userIds) {
		LoginService service = new LoginService( this );
		return service.getUserNames(userIds);
	}

	public long addConfirmRegistration( LoginData login ) {
		long registration = Math.abs( new Random().nextLong());
		this.confirmation.put(registration, login);
		return registration;
	}

	public long addForgotPassword( ILoginUser login ) {
		this.confirmation.put( login.getSecurity(),  new LoginData( login ));
		return login.getSecurity();
	}

	public LoginData getStoredUser( long confirmation ) {
		if( confirmation < 0)
			return null;
		return this.confirmation.remove(confirmation);
	}

	public boolean logout(long loginId, long security ) {
		ILoginUser user = getLoginUser(loginId, security );
		if( user == null )
			return false;
		this.removeUser(user);
		return true;
	}
}