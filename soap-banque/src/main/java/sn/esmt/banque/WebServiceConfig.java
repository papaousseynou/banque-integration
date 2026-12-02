package sn.esmt.banque;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

@Configuration
public class WebServiceConfig {

    @Bean(name = "banque")                       // -> /ws/banque.wsdl
    public DefaultWsdl11Definition banque(XsdSchema banqueSchema) {
        var wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("BanquePort");
        wsdl.setLocationUri("/ws");
        wsdl.setTargetNamespace("http://esmt.sn/banque");
        wsdl.setSchema(banqueSchema);
        return wsdl;
    }

    @Bean
    public XsdSchema banqueSchema() {
        return new SimpleXsdSchema(new ClassPathResource("banque.xsd"));
    }
}
