package org.spring.boot.admin.ai.code.prompt;

public enum ReviewType {
	//好评
	POSITIVE,   
	//差评
	NEGATIVE,   
	//既有好评，也有差评
	MIXEO,      
	//没有明确态度
	NEUTRAL  
}
