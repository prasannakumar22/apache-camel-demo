<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform"
                xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
    <xsl:output method="xml" indent="yes"/>

    <!-- Input: SOAP Envelope with <Employee><id>123</id><name>John</name><dept>IT</dept></Employee> -->
    <!-- Output: <Employee><id>123</id><name>John</name></Employee> -->

    <xsl:template match="/">
        <Employee>
            <id><xsl:value-of select="//Employee/id"/></id>
            <name><xsl:value-of select="//Employee/name"/></name>
        </Employee>
    </xsl:template>
</xsl:stylesheet>