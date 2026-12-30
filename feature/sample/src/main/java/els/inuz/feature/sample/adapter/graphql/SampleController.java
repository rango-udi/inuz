package els.inuz.feature.sample.adapter.graphql;

import els.inuz.feature.sample.application.SampleService;
import els.inuz.platform.core.contract.error.BusinessException;
import els.inuz.platform.core.contract.error.CoreError;
import els.inuz.platform.core.contract.error.ErrorMessages;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.graphql.data.method.annotation.*;
import org.springframework.stereotype.Controller;

import java.util.*;
import java.util.function.Supplier;

@Controller
class SampleController {
    private final SampleService service;
    private final ErrorMessages messages;

    SampleController(SampleService service, ErrorMessages messages) {
        this.service = service;
        this.messages = messages;
    }

    record Input(String title, String body, UUID parentId) {}

    record Update(UUID id, String title, String body, long version) {}

    record Delete(UUID id, long version) {}

    record Payload(SampleService.Entry entry, List<ErrorMessages.Text> userErrors) {}

    @QueryMapping
    SampleService.Entry sampleEntry(@Argument UUID id) {
        return service.find(id);
    }

    @QueryMapping
    SampleService.Connection sampleEntries(@Argument int first, @Argument String after) {
        return service.list(first, after);
    }

    @MutationMapping
    Payload createSampleEntry(@Argument Input input, Locale locale) {
        return result(() -> service.create(input.title(), input.body(), input.parentId()), locale);
    }

    @MutationMapping
    Payload updateSampleEntry(@Argument Update input, Locale locale) {
        return result(
                () -> service.update(input.id(), input.title(), input.body(), input.version()),
                locale);
    }

    @MutationMapping
    Payload deleteSampleEntry(@Argument Delete input, Locale locale) {
        return result(() -> service.remove(input.id(), input.version()), locale);
    }

    private Payload result(Supplier<SampleService.Entry> action, Locale locale) {
        try {
            return new Payload(action.get(), List.of());
        } catch (BusinessException ex) {
            return new Payload(null, List.of(messages.resolve(ex.error(), locale)));
        } catch (OptimisticLockingFailureException ex) {
            return new Payload(
                    null, List.of(messages.resolve(CoreError.CONCURRENT_UPDATE, locale)));
        }
    }
}
