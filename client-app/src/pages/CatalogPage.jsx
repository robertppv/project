import useCategories from "../useCategories";
import CatalogTab from "../components/CatalogTab";

export default function CatalogPage() {
  const { categoryName } = useCategories();

  return (
    <div>
      <h3 className="mb-3">Catalog</h3>
      <CatalogTab categoryName={categoryName} />
    </div>
  );
}
