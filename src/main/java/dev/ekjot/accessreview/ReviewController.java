package dev.ekjot.accessreview;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ReviewController {

  private final ReviewService service;

  public ReviewController(ReviewService service) {
    this.service = service;
  }

  @GetMapping("/findings")
  public List<Finding> findings() {
    return service.all();
  }

  @GetMapping("/findings/{id}/history")
  public List<Change> history(@PathVariable("id") int id) {
    return service.history(id);
  }

  @PostMapping("/findings/{id}/decision")
  public Finding decide(@PathVariable("id") int id, @RequestBody ReviewService.Decision decision) {
    return service.decide(id, decision);
  }

  @PostMapping("/imports")
  public ReviewService.ImportResult runImport() {
    return service.importAccounts();
  }
}
