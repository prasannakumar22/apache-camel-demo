<?xml version="1.0" encoding="UTF-8"?>
<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
    <xsl:output method="xml" indent="yes"/>

    <!-- Input: <Employee><id>123</id><name>John</name></Employee> -->
    <!-- Output: <soapenv:Envelope><soapenv:Body><GetEmployeeRequest><id>123</id></GetEmployeeRequest></soapenv:Body></soapenv:Envelope> -->

    <xsl:template match="/">
        <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
            <soapenv:Body>
                <GetEmployeeRequest>
                    <id><xsl:value-of select="//Employee/id"/></id>
                </GetEmployeeRequest>
            </soapenv:Body>
        </soapenv:Envelope>
    </xsl:template>
</xsl:stylesheet>