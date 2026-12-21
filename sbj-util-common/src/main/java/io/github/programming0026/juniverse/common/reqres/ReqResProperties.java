package io.github.programming0026.juniverse.common.reqres;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;

/**
 * The data of a request and its response, as they are logged.
 *
 * @param method the method
 * @param path the path
 * @param query the query
 * @param requestHeaders the request headers
 * @param requestBody the request body
 * @param status the status
 * @param responseHeaders the response headers
 * @param responseBody the response body
 * @param remoteAddress the remote address
 * @param excludeUrls the exclude urls
 * @param hideRequestFields the hide request fields
 * @param hideResponseFields the hide response fields
 * @param hideHeaders the hide headers
 * @param hideParams the hide params
 * @author Java Universe
 */
public record ReqResProperties(
		String method,
		String path,
		String query,
		Map<String, String> requestHeaders,
		String requestBody,
		int status,
		Map<String, String> responseHeaders,
		String responseBody,
		String remoteAddress,
		String[] excludeUrls,
		String[] hideRequestFields,
		String[] hideResponseFields,
		String[] hideHeaders,
		String[] hideParams) {

	/**
	 * Compares the values of two instances. The arrays are compared by content, not by reference.
	 *
	 * @param other the other object
	 * @return true if both have the same values
	 */
	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof ReqResProperties(
				String method1, String path1, String query1,
				Map<String, String> headers, String body, int status1,
				Map<String, String> responseHeaders1, String responseBody1, String address,
				String[] urls, String[] requestFields, String[] responseFields,
				String[] hideHeaders1, String[] params
		))) {
			return false;
		}
		return status == status1
				&& Objects.equals(method, method1)
				&& Objects.equals(path, path1)
				&& Objects.equals(query, query1)
				&& Objects.equals(requestHeaders, headers)
				&& Objects.equals(requestBody, body)
				&& Objects.equals(responseHeaders, responseHeaders1)
				&& Objects.equals(responseBody, responseBody1)
				&& Objects.equals(remoteAddress, address)
				&& Arrays.equals(excludeUrls, urls)
				&& Arrays.equals(hideRequestFields, requestFields)
				&& Arrays.equals(hideResponseFields, responseFields)
				&& Arrays.equals(hideHeaders, hideHeaders1)
				&& Arrays.equals(hideParams, params);
	}

	/**
	 * Hash code of the values. The arrays are hashed by content, not by reference.
	 *
	 * @return the hash code
	 */
	@Override
	public int hashCode() {
		int result = Objects.hash(method, path, query, requestHeaders, requestBody, status, responseHeaders,
				responseBody, remoteAddress);
		result = 31 * result + Arrays.hashCode(excludeUrls);
		result = 31 * result + Arrays.hashCode(hideRequestFields);
		result = 31 * result + Arrays.hashCode(hideResponseFields);
		result = 31 * result + Arrays.hashCode(hideHeaders);
		result = 31 * result + Arrays.hashCode(hideParams);
		return result;
	}

	/**
	 * Text with the values. The arrays show their content. The headers and the bodies are left out, because
	 * they have the data that is still not masked and this text could end up in a log.
	 *
	 * @return the text
	 */
	@Override
	public String toString() {
		return "ReqResProperties[method=" + method + ", path=" + path + ", query=" + query
				+ ", status=" + status + ", remoteAddress=" + remoteAddress
				+ ", excludeUrls=" + Arrays.toString(excludeUrls)
				+ ", hideRequestFields=" + Arrays.toString(hideRequestFields)
				+ ", hideResponseFields=" + Arrays.toString(hideResponseFields)
				+ ", hideHeaders=" + Arrays.toString(hideHeaders)
				+ ", hideParams=" + Arrays.toString(hideParams) + "]";
	}

	/**
	 * Creates a builder.
	 *
	 * @return the builder
	 */
	public static Builder builder() {
		return new Builder();
	}

	/**
	 * Builder of {@link ReqResProperties}.
	 */
	public static final class Builder {

		/** The method. */
		private String method;

		/** The path. */
		private String path;

		/** The query. */
		private String query;

		/** The request headers. */
		private Map<String, String> requestHeaders;

		/** The request body. */
		private String requestBody;

		/** The status. */
		private int status;

		/** The response headers. */
		private Map<String, String> responseHeaders;

		/** The response body. */
		private String responseBody;

		/** The remote address. */
		private String remoteAddress;

		/** The exclude urls. */
		private String[] excludeUrls;

		/** The hide request fields. */
		private String[] hideRequestFields;

		/** The hide response fields. */
		private String[] hideResponseFields;

		/** The hide headers. */
		private String[] hideHeaders;

		/** The hide params. */
		private String[] hideParams;

		private Builder() {
		}

		/**
		 * Sets the method.
		 *
		 * @param method the method
		 * @return this builder
		 */
		public Builder method(String method) {
			this.method = method;
			return this;
		}

		/**
		 * Sets the path.
		 *
		 * @param path the path
		 * @return this builder
		 */
		public Builder path(String path) {
			this.path = path;
			return this;
		}

		/**
		 * Sets the query.
		 *
		 * @param query the query
		 * @return this builder
		 */
		public Builder query(String query) {
			this.query = query;
			return this;
		}

		/**
		 * Sets the request headers.
		 *
		 * @param requestHeaders the request headers
		 * @return this builder
		 */
		public Builder requestHeaders(Map<String, String> requestHeaders) {
			this.requestHeaders = requestHeaders;
			return this;
		}

		/**
		 * Sets the request body.
		 *
		 * @param requestBody the request body
		 * @return this builder
		 */
		public Builder requestBody(String requestBody) {
			this.requestBody = requestBody;
			return this;
		}

		/**
		 * Sets the status.
		 *
		 * @param status the status
		 * @return this builder
		 */
		public Builder status(int status) {
			this.status = status;
			return this;
		}

		/**
		 * Sets the response headers.
		 *
		 * @param responseHeaders the response headers
		 * @return this builder
		 */
		public Builder responseHeaders(Map<String, String> responseHeaders) {
			this.responseHeaders = responseHeaders;
			return this;
		}

		/**
		 * Sets the response body.
		 *
		 * @param responseBody the response body
		 * @return this builder
		 */
		public Builder responseBody(String responseBody) {
			this.responseBody = responseBody;
			return this;
		}

		/**
		 * Sets the remote address.
		 *
		 * @param remoteAddress the remote address
		 * @return this builder
		 */
		public Builder remoteAddress(String remoteAddress) {
			this.remoteAddress = remoteAddress;
			return this;
		}

		/**
		 * Sets the exclude urls.
		 *
		 * @param excludeUrls the exclude urls
		 * @return this builder
		 */
		public Builder excludeUrls(String[] excludeUrls) {
			this.excludeUrls = excludeUrls;
			return this;
		}

		/**
		 * Sets the hide request fields.
		 *
		 * @param hideRequestFields the hide request fields
		 * @return this builder
		 */
		public Builder hideRequestFields(String[] hideRequestFields) {
			this.hideRequestFields = hideRequestFields;
			return this;
		}

		/**
		 * Sets the hide response fields.
		 *
		 * @param hideResponseFields the hide response fields
		 * @return this builder
		 */
		public Builder hideResponseFields(String[] hideResponseFields) {
			this.hideResponseFields = hideResponseFields;
			return this;
		}

		/**
		 * Sets the fields that are hidden in both the request and the response.
		 *
		 * @param hideFields the fields to hide
		 * @return this builder
		 */
		public Builder hideFields(String[] hideFields) {
			this.hideRequestFields = hideFields;
			this.hideResponseFields = hideFields;
			return this;
		}

		/**
		 * Sets the hide headers.
		 *
		 * @param hideHeaders the hide headers
		 * @return this builder
		 */
		public Builder hideHeaders(String[] hideHeaders) {
			this.hideHeaders = hideHeaders;
			return this;
		}

		/**
		 * Sets the hide params.
		 *
		 * @param hideParams the hide params
		 * @return this builder
		 */
		public Builder hideParams(String[] hideParams) {
			this.hideParams = hideParams;
			return this;
		}

		/**
		 * Builds the Req res properties.
		 *
		 * @return the Req res properties
		 */
		public ReqResProperties build() {
			return new ReqResProperties(
				method,
				path,
				query,
				requestHeaders,
				requestBody,
				status,
				responseHeaders,
				responseBody,
				remoteAddress,
				excludeUrls,
				hideRequestFields,
				hideResponseFields,
				hideHeaders,
				hideParams);
		}
	}
}
