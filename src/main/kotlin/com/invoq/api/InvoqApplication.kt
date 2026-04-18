package com.invoq.api

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class InvoqApplication

fun main(args: Array<String>) {
	runApplication<InvoqApplication>(*args)
}
