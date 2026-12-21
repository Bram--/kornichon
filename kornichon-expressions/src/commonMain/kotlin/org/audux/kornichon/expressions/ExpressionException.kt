package org.audux.kornichon.expressions

/**
 * Thrown when a step expression cannot be compiled, for example because it is malformed or
 * references an unknown parameter type.
 */
public class ExpressionException(message: String) : IllegalArgumentException(message)
