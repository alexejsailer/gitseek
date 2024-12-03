package com.dualexec.gitbot.state.exception;

public class ResourceCreationException extends RuntimeException {

	/**
	 * 
	 */
	private static final long serialVersionUID = 7661191344826487652L;

	private Long resourceId;

	public ResourceCreationException(Long resourceId, String message) {
		super(message);
		this.setResourceId(resourceId);
	}

	public Long getResourceId() {
		return resourceId;
	}

	public void setResourceId(Long resourceId) {
		this.resourceId = resourceId;
	}

}
