package com.rebalancer.dashboard;

import com.rebalancer.common.ApiException;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ControllerAdvice;

/** GraphQL always answers 200, so problems are reported in the response's "errors" list instead. */
@ControllerAdvice
class GraphQlErrors {

	@GraphQlExceptionHandler
	GraphQLError handle(ApiException exception, DataFetchingEnvironment environment) {
		ErrorType type = exception.getStatus() == HttpStatus.NOT_FOUND ? ErrorType.NOT_FOUND : ErrorType.BAD_REQUEST;
		return GraphqlErrorBuilder.newError(environment).errorType(type).message(exception.getMessage()).build();
	}

	/** An argument of the wrong type, such as an id that is not a UUID. */
	@GraphQlExceptionHandler
	GraphQLError handle(BindException exception, DataFetchingEnvironment environment) {
		return GraphqlErrorBuilder.newError(environment).errorType(ErrorType.BAD_REQUEST)
				.message("An argument has the wrong format").build();
	}

}
