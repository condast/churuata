package org.churuata.digital.organisation.core;

import org.churuata.digital.organisation.entries.AccountEntryPoint;
import org.churuata.digital.organisation.entries.ActiveEntryPoint;
import org.churuata.digital.organisation.entries.AddressEntryPoint;
import org.churuata.digital.organisation.entries.BannerEntryPoint;
import org.condast.commons.strings.StringUtils;
import org.condast.js.commons.rwt.AbstractEntryPage;
import org.condast.js.commons.rwt.IEntryPage;
import org.eclipse.rap.rwt.application.EntryPoint;

public class OrganisationEntries{

	public static final String S_PAGE = "page";

	public enum Pages implements IEntryPage{
		ACCOUNT,
		ADDRESS,
		ACTIVE,
		BANNER,
		CONTACTS,
		CREATE,
		EDIT,
		EDIT_PROFILE,
		LOCATION,
		LOGIN,
		LOGOFF,
		MAP,
		ORGANISATION,
		ORGANISATIONS,
		SERVICES,
		READY, 
		REGISTER,
		GET_EMAIL,
		REGISTER_SERVICE,
		ADD_CONTACT,
		ADD_ORGANISATION,
		ADD_SERVICES,
		SHOW_LEGAL,
		CONFIRM_SERVICE,
		ADMIN,
		EDIT_ADMIN,
		USERS,
		ACCEPTANCE;
	
		private IEntryPage page = (IEntryPage) new AbstractEntryPage<Pages>(this){

			@Override
			public EntryPoint getEntryPoint() {
				switch( super.getPage()){
				case ACCOUNT:
					return new AccountEntryPoint();
				case ADDRESS:
					return new AddressEntryPoint();
		        case ACTIVE:
					return new ActiveEntryPoint();
		        case BANNER:
					return new BannerEntryPoint();
				default:
					return null;
				}
			}
		};

	    @Override
	    public String toPath() {
	        return page.toPath();
	    }

	    @Override
	    public String getTitle() {
	        return page.getTitle();
	    }

		@Override
		public String getDomain() {
			return page.getDomain();
		}

		@Override
		public void setDomain(String domain) {
			page.setDomain(domain);
		}

		@Override
		public EntryPoint getEntryPoint() {
			return this.page.getEntryPoint();
		}

	    @Override
	    public String toString() {
	        return page.toString();
	    }

	    @Override
	    public boolean equals(IEntryPage page) {
	        return this.page.equals(page);
	    }

		public static boolean isValid( String str ) {
			if( StringUtils.isEmpty(str))
				return false;
			for( Pages page: values()) {
				if( page.name().toLowerCase().equals(str.toLowerCase()))
					return true;
			}
			return false;
		}

		public static Pages toPage( String str ) {
			if( StringUtils.isEmpty(str))
				return null;
			for( Pages page: values()) {
				if( page.name().toLowerCase().equals(str.toLowerCase()))
					return page;
			}
			return null;
		}
	}
}