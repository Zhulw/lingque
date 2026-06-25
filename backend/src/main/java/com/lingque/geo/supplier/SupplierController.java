package com.lingque.geo.supplier;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SupplierController {
  private final SupplierService supplierService;

  public SupplierController(SupplierService supplierService) {
    this.supplierService = supplierService;
  }

  @GetMapping("/suppliers")
  public List<SupplierInfo> list() {
    return supplierService.list();
  }

  @GetMapping("/suppliers/meijiehezi/config")
  public Map<String, Object> meijieheziConfig() {
    return supplierService.meijieheziConfig();
  }

  @PostMapping("/suppliers/meijiehezi/configure")
  public SupplierInfo configureMeijiehezi() {
    return supplierService.configureMeijiehezi();
  }

  @PostMapping("/suppliers/meijiehezi/test")
  public Map<String, Object> testMeijiehezi() {
    return supplierService.testMeijiehezi();
  }
}
