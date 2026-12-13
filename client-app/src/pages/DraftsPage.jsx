import useCategories from "../useCategories";
import DraftsTab from "../components/DraftsTab";

export default function DraftsPage() {
  const { categoryName } = useCategories();

  return (
    <div>
      <h3 className="mb-3">AI proposals</h3>
      <DraftsTab categoryName={categoryName} />
    </div>
  );
}
